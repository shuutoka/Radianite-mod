import com.google.gson.*;
import com.google.gson.stream.*;
import java.nio.file.*;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;

/** Offline compiler for build profiles. No config file is opened by a running world. */
public class Prepare {
    static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    static void fail(String key,String reason){throw new IllegalArgumentException(key+": "+reason);}
    static JsonElement read(JsonReader in,String path)throws Exception{
        if(in.peek()==JsonToken.BEGIN_OBJECT){
            var o=new JsonObject();in.beginObject();
            while(in.hasNext()){String k=in.nextName();if(o.has(k))fail(path+"."+k,"duplicate key");o.add(k,read(in,path+"."+k));}
            in.endObject();return o;
        }
        return JsonParser.parseReader(in);
    }
    static JsonObject load(Path p)throws Exception{
        try(var r=new JsonReader(Files.newBufferedReader(p))){
            r.setStrictness(Strictness.STRICT);var root=read(r,p.toString()).getAsJsonObject();
            if(r.peek()!=JsonToken.END_DOCUMENT)fail(p.toString(),"trailing data");return root;
        }
    }
    static void flatten(JsonObject o,String prefix,Map<String,JsonElement> m){
        for(var e:o.entrySet()){String k=prefix+e.getKey();if(e.getKey().contains("."))fail(k,"unexpected dotted key");
            if(e.getValue().isJsonObject()){if(e.getValue().getAsJsonObject().size()==0)fail(k,"empty group");flatten(e.getValue().getAsJsonObject(),k+".",m);}
            else m.put(k,e.getValue());}
    }
    static String hash(String s)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}
    public static void main(String[] args)throws Exception{
        Path root=Path.of(args[0]),out=Path.of(args[1]),tools=root.resolve("config-tools");
        var schema=load(tools.resolve("schema.json"));var config=load(root.resolve("radianite-config.json"));var ref=load(root.resolve("radianite-config.default.json"));
        var m=new TreeMap<String,JsonElement>();var defaults=new TreeMap<String,JsonElement>();flatten(config,"",m);flatten(ref,"",defaults);
        if(!hash(defaults.toString()).equals("505f5ea4442c8cf2e500623756ddde68b71c42afedefc47b85e64a8a7803722b"))fail("radianite-config.default.json","reference has been changed");
        StringBuilder java=new StringBuilder("package fr.lotaku.radiantisles.world;\npublic final class BuildTuning { private BuildTuning() {}\n");
        for(String k:m.keySet())if(!schema.has(k))fail(k,"unknown setting");
        for(String k:schema.keySet()){
            var v=m.get(k);if(v==null||!v.isJsonPrimitive())fail(k,"required scalar value");
            if(k.equals("mobs.mode")){
                if(!v.getAsJsonPrimitive().isString() || !List.of("vanilla","adaptive","local_cap").contains(v.getAsString()))
                    fail(k,"expected vanilla, adaptive or local_cap");
                java.append("public static final String MOBS_MODE=").append(v).append(";\n");
                continue;
            }
            boolean bool=defaults.get(k).getAsJsonPrimitive().isBoolean();var p=v.getAsJsonPrimitive();
            if(bool?!p.isBoolean():!p.isNumber())fail(k,bool?"expected boolean":"expected integer");
            var spec=schema.getAsJsonObject(k);if(!bool){int n;try{n=p.getAsBigDecimal().intValueExact();}catch(ArithmeticException ex){throw new IllegalArgumentException(k+": expected integer",ex);}
                if(n<spec.get("min").getAsInt()||n>spec.get("max").getAsInt())fail(k,"outside "+spec.get("min")+".."+spec.get("max"));m.put(k,new JsonPrimitive(n));}
            java.append("public static final ").append(bool?"boolean ":"int ").append(k.toUpperCase(Locale.ROOT).replace('.','_')).append("=").append(m.get(k)).append(";\n");
        }
        java.util.function.ToIntFunction<String> n=k->m.get(k).getAsInt();
        if(n.applyAsInt("mobs.minY")>n.applyAsInt("mobs.maxY") || n.applyAsInt("mobs.minY")<n.applyAsInt("world.minY") ||
           n.applyAsInt("mobs.maxY")>=n.applyAsInt("world.topExclusive"))fail("mobs.minY / mobs.maxY","expected ordered boundaries inside the dimension");
        if(n.applyAsInt("gameplay.featherMinTicks")>n.applyAsInt("gameplay.featherMaxTicks"))fail("gameplay.featherMinTicks","exceeds maximum");
        var cats=config.getAsJsonObject("categories");int starters=0;
        for(String name:cats.keySet()){String k="categories."+name+".";
            for(String suffix:List.of("Radius","Depth","Y"))if(n.applyAsInt(k+"min"+suffix)>n.applyAsInt(k+"max"+suffix))fail(k+"min"+suffix,"exceeds maximum");
            if(m.get(k+"starter").getAsBoolean()){
                if(!m.get(k+"enabled").getAsBoolean()||n.applyAsInt(k+"minRadius")<16)fail(k+"starter","requires an enabled category with a safe footprint");starters++;}
        }
        if(config.getAsJsonObject("starterBiomes").entrySet().stream().noneMatch(e->e.getValue().getAsBoolean()))fail("starterBiomes","at least one safe starter biome is required");
        if(n.applyAsInt("caves.minY")>n.applyAsInt("caves.maxY"))fail("caves.minY","exceeds maximum");
        if(starters==0)fail("categories","at least one safe starter category is required");
        if(n.applyAsInt("world.minY")%16!=0||n.applyAsInt("world.topExclusive")%16!=0)fail("world","dimension bounds must be multiples of 16");
        if(n.applyAsInt("water.lakePercent")+n.applyAsInt("water.riverPercent")>100)fail("water.riverPercent","lake and river probabilities exceed 100%");
        if(List.of("ordinary","lush","dripstone","deepDark").stream().mapToInt(s->n.applyAsInt("caves."+s)).sum()==0)fail("caves","empty biome ticket pool");
        int top=n.applyAsInt("snow.top"), thickness=n.applyAsInt("snow.thickness"),min=n.applyAsInt("snow.minimum");
        int roof=n.applyAsInt("lower.roof"),variation=n.applyAsInt("lower.variation"),bottom=n.applyAsInt("world.minY");
        int lowest=top-n.applyAsInt("snow.upperAmplitude")-thickness+1;
        if(min>thickness || top+n.applyAsInt("snow.upperAmplitude")+n.applyAsInt("snow.clearance")>=-64
                || lowest<=bottom)fail("snow","invalid thickness or island clearance");
        if(roof+variation+n.applyAsInt("lower.separation")>=lowest || roof-variation-bottom<52)
            fail("lower","leave at least 52 blocks of rock and the specified gap below snow");
        String fingerprint=hash(m.toString());var world=new TreeMap<>(m);var refWorld=new TreeMap<>(defaults);
        for(var map:List.of(world,refWorld))map.keySet().removeIf(k->k.startsWith("maps.")||k.startsWith("mobs.")||k.startsWith("ember.")||k.startsWith("gameplay."));
        String profile=world.equals(refWorld)?"official":hash(world.toString());
        java.append("public static final String WORLD_KEY=\""+profile+"\", FINGERPRINT=\""+fingerprint+"\"; public static final boolean OFFICIAL="+m.equals(defaults)+";\n}");
        Path src=out.resolve("java/fr/lotaku/radiantisles/world/BuildTuning.java");Files.createDirectories(src.getParent());Files.writeString(src,java);
        Path res=out.resolve("resources");Files.createDirectories(res);Files.writeString(res.resolve("radianite-config.json"),JSON.toJson(config)+"\n");
        ChocolateProfile.generate(tools,res,config);
        Path templates=tools.resolve("templates");
        try(var paths=Files.walk(templates)){for(Path p:paths.filter(Files::isRegularFile).toList()){
            var o=load(p);
            if(o.has("dimensions"))o.getAsJsonObject("dimensions").getAsJsonObject("minecraft:overworld").getAsJsonObject("generator").addProperty("build_profile",profile);
            else {int low=n.applyAsInt("world.minY"),height=n.applyAsInt("world.topExclusive")-low;o.addProperty("min_y",low);o.addProperty("height",height);o.addProperty("logical_height",height);}
            Path dest=res.resolve(templates.relativize(p));Files.createDirectories(dest.getParent());Files.writeString(dest,JSON.toJson(o)+"\n");}}
        System.out.println("Radianite build profile: "+(m.equals(defaults)?"official":"custom")+"; world="+profile+"; config="+fingerprint);
    }
}
