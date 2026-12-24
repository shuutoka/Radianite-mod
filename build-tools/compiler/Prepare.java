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
    static String hash(String s)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}
    static JsonObject expand(Map<String, JsonElement> values){
        var config=new JsonObject();
        for(var item:values.entrySet()){
            var group=config;
            var parts=item.getKey().split("\\.");
            for(int i=0;i<parts.length-1;i++){
                if(!group.has(parts[i]))group.add(parts[i],new JsonObject());
                group=group.getAsJsonObject(parts[i]);
            }
            group.add(parts[parts.length-1],item.getValue());
        }
        return config;
    }
    static void require(JsonObject obj,String key,Object value){
        if(!JSON.toJsonTree(value).equals(obj.get(key)))
            fail(key,"expected "+value+"; migrate this profile explicitly before use");
    }
    public static void main(String[] args)throws Exception{
        Path root=Path.of(args[0]),out=Path.of(args[1]),tools=root.resolve("config");
        String edition=args[2],version=args[3],revision=args[4];
        String target=args.length>6?args[6]:"26.3", status=args.length>7?args[7]:"official";
        boolean chocolate=edition.equals("chocolate");
        if(!chocolate && !edition.equals("vanilla"))fail(edition,"unknown edition");
        var catalog=load(tools.resolve("schema/settings.json"));
        require(catalog,"schemaVersion",1);
        var schema=new JsonObject();
        var defaults=new TreeMap<String,JsonElement>();
        defaults.put("schemaVersion",new JsonPrimitive(1));
        for(var e:catalog.getAsJsonObject("settings").entrySet()){
            var spec=e.getValue().getAsJsonObject();
            String key=e.getKey();
            require(spec,"id",key);
            if(!spec.getAsJsonArray("editions").contains(new JsonPrimitive(edition)))continue;
            if(!spec.getAsJsonArray("minecraft").contains(new JsonPrimitive("26.3")))fail(key,"unsupported target");
            if(spec.has("overrides") && spec.getAsJsonObject("overrides").has(edition))
                spec.getAsJsonObject("overrides").getAsJsonObject(edition).entrySet().forEach(x->spec.add(x.getKey(),x.getValue()));
            schema.add(key,spec);
            defaults.put(key,spec.get("default"));
        }
        var input=load(Path.of(args[5]));
        var keys=Set.of("format","edition","schemaVersion","name","minecraft","sourceVersion","parameters");
        for(String k:input.keySet())if(!keys.contains(k))fail(k,"unexpected profile field");
        require(input,"format",1);require(input,"edition",edition);require(input,"schemaVersion",1);
        require(input,"minecraft",target);require(input,"sourceVersion",version);
        if(!input.has("name")||!input.get("name").isJsonPrimitive()||!input.getAsJsonPrimitive("name").isString()
                ||input.get("name").getAsString().isBlank())fail("name","expected a non-empty profile name");
        if(!input.has("parameters")||!input.get("parameters").isJsonObject())fail("parameters","expected a map of setting IDs");
        var m=new LinkedHashMap<String,JsonElement>();
        m.put("schemaVersion",defaults.get("schemaVersion"));
        for(String key:schema.keySet())m.put(key,defaults.get(key));
        for(var e:input.getAsJsonObject("parameters").entrySet()){
            if(!schema.has(e.getKey()))fail(e.getKey(),"unknown, obsolete or unavailable in "+edition);
            m.put(e.getKey(),e.getValue());
        }
        var config=expand(m);
        if(!hash(defaults.toString()).equals(chocolate?"50a2f2d6d1444417e24997268c1369576ed6b9172679ea52783fd1388fd1fe0e":"2688f514ebe4a7ca5d89c2d232707f9df398ea43174f19996946c7b76fe8a147"))fail("settings.json","reference defaults have changed");
        StringBuilder java=new StringBuilder("package fr.lotaku.radiantisles.world;\npublic final class BuildTuning { private BuildTuning() {}\n");
        java.append("public static final int SCHEMAVERSION=1;\nprivate static final TuningResource DATA=new TuningResource("+m.size()+");\n");
        for(String k:schema.keySet()){
            var v=m.get(k);
            var spec=schema.getAsJsonObject(k);
            Values.validate(k,spec,v);
            String type=spec.get("type").getAsString();
            if(type.equals("enum")){
                java.append("public static final String ").append(k.toUpperCase(Locale.ROOT).replace('.','_')).append("=DATA.string(\"").append(k).append("\");\n");
                continue;
            }
            if(type.equals("integer"))m.put(k,new JsonPrimitive(v.getAsBigDecimal().intValueExact()));
            boolean bool=type.equals("boolean");
            if(!bool && !type.equals("integer"))continue; // Structured values stay in the effective JSON.
            java.append("public static final ").append(bool?"boolean ":"int ").append(k.toUpperCase(Locale.ROOT).replace('.','_')).append("=DATA.").append(bool?"flag":"number").append("(\"").append(k).append("\");\n");
        }
        java.util.function.ToIntFunction<String> n=k->m.get(k).getAsInt();
        if(n.applyAsInt("mobs.minY")>n.applyAsInt("mobs.maxY") || n.applyAsInt("mobs.minY")<n.applyAsInt("world.minY") ||
           n.applyAsInt("mobs.maxY")>=n.applyAsInt("world.topExclusive"))fail("mobs.minY / mobs.maxY","expected ordered boundaries inside the dimension");
        if(chocolate && n.applyAsInt("gameplay.featherMinTicks")>n.applyAsInt("gameplay.featherMaxTicks"))fail("gameplay.featherMinTicks","exceeds maximum");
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
        if(chocolate){
        int top=n.applyAsInt("snow.top"), thickness=n.applyAsInt("snow.thickness"),min=n.applyAsInt("snow.minimum");
        int roof=n.applyAsInt("lower.roof"),variation=n.applyAsInt("lower.variation"),bottom=n.applyAsInt("world.minY");
        int lowest=top-n.applyAsInt("snow.upperAmplitude")-thickness+1;
        if(min>thickness || top+n.applyAsInt("snow.upperAmplitude")+n.applyAsInt("snow.clearance")>=-64
                || lowest<=bottom)fail("snow","invalid thickness or island clearance");
        if(roof+variation+n.applyAsInt("lower.separation")>=lowest || roof-variation-bottom<52)
            fail("lower","leave at least 52 blocks of rock and the specified gap below snow");
        }
        config=expand(m);
        String fingerprint=hash(new TreeMap<>(m).toString());var world=new TreeMap<>(m);var refWorld=new TreeMap<>(defaults);
        for(var map:List.of(world,refWorld))map.keySet().removeIf(k->k.startsWith("maps.")||k.startsWith("mobs.")||k.startsWith("ember.")||k.startsWith("gameplay."));
        String profile=world.equals(refWorld)?"official":hash(world.toString());
        java.append("public static final String FINGERPRINT=DATA.fingerprint(), WORLD_KEY=DATA.worldHash().equals(\""+hash(refWorld.toString())+"\")?\"official\":DATA.worldHash(); public static final boolean OFFICIAL=FINGERPRINT.equals(\""+hash(defaults.toString())+"\");\n}");
        Path src=out.resolve("java/fr/lotaku/radiantisles/world/BuildTuning.java");Files.createDirectories(src.getParent());Files.writeString(src,java);
        Path res=out.resolve("resources");Files.createDirectories(res);Files.writeString(res.resolve("radianite-config.json"),JSON.toJson(config)+"\n");
        var tuning=new StringBuilder();
        for(var e:new TreeMap<>(m).entrySet())tuning.append(e.getKey()).append("=").append(e.getValue()).append("\n");
        Files.writeString(res.resolve("radianite-tuning.properties"),tuning);

        if(chocolate)ChocolateProfile.generate(root.resolve("editions/chocolate"),res,config);
        var build=new JsonObject();
        build.addProperty("edition",edition);build.addProperty("version",version);
        build.addProperty("minecraft",target);build.addProperty("compatibility",status);build.addProperty("schemaVersion",1);
        build.addProperty("sourceRevision",revision);
        build.addProperty("type",!status.equals("official")?"experimental":m.equals(defaults)?"official":"custom");
        if(!status.equals("official"))build.addProperty("warning","Unofficial target: compilation does not guarantee runtime or save integrity. Back up worlds.");
        build.addProperty("fingerprint",fingerprint);
        build.addProperty("configuration","radianite-config.json");
        build.addProperty("forgeFormat",1);
        Files.writeString(res.resolve("radianite-build.json"),JSON.toJson(build)+"\n");
        Path templates=tools.resolve("templates");
        try(var paths=Files.walk(templates)){for(Path p:paths.filter(Files::isRegularFile).toList()){
            var o=load(p);
            if(o.has("dimensions"))o.getAsJsonObject("dimensions").getAsJsonObject("minecraft:overworld").getAsJsonObject("generator").addProperty("build_profile",profile);
            else {int low=n.applyAsInt("world.minY"),height=n.applyAsInt("world.topExclusive")-low;o.addProperty("min_y",low);o.addProperty("height",height);o.addProperty("logical_height",height);}
            Path dest=res.resolve(templates.relativize(p));Files.createDirectories(dest.getParent());Files.writeString(dest,JSON.toJson(o)+"\n");}}
        System.out.println("Radianite build profile: "+(m.equals(defaults)?"official":"custom")+"; world="+profile+"; config="+fingerprint);
    }
}
