import com.google.gson.*;
import java.nio.file.*;
import java.util.Map;

/** Generate the actual registry data rather than overriding vanilla placement at runtime. */
final class ChocolateProfile {
    // Stabilize Map.of object keys without changing weighted array order.
    static JsonElement ordered(JsonElement e){
        if(e.isJsonArray()){
            var out=new JsonArray();
            for(var item:e.getAsJsonArray())out.add(ordered(item));
            return out;
        }
        if(!e.isJsonObject())return e;
        var obj=e.getAsJsonObject();
        var out=new JsonObject();
        for(String k:new java.util.TreeSet<>(obj.keySet()))out.add(k,ordered(obj.get(k)));
        return out;
    }
    private static void write(Path root,String key,Object value)throws Exception{
        Path out=root.resolve(key+".json");
        Files.createDirectories(out.getParent());
        Files.writeString(out,Prepare.JSON.toJson(ordered(Prepare.JSON.toJsonTree(value)))+"\n");
    }
    static void generate(Path tools,Path out,JsonObject config)throws Exception{
        var root=out.resolve("data/radiant_isles");
        var ember=config.getAsJsonObject("ember");
        var cooking=Prepare.load(tools.resolve("cooking.json"));
        cooking.add("left",ember.get("burnTicks"));
        write(root,"context_int_provider/ember_cooking",cooking);
        write(root,"context_int_provider/ember_brewing",ember.get("brewingUses"));
        var salts=Map.of("cache",565401,"drypond",565402,"igloopond",565403,"pond",565404,
                         "secret",565405,"cherry_rest",565406,"lava_complex",565407,"treerock",565408,"floating_plants",565409,"rocky_talus",565410);
        for(var entry:config.getAsJsonObject("sites").entrySet()){
            String name=entry.getKey();
            var settings=entry.getValue().getAsJsonObject();
            int spacing=settings.get("spacing").getAsInt();
            var placement=Map.of("type","minecraft:random_spread","spacing",spacing,"separation",spacing/3,"salt",salts.get(name));
            var set=root.resolve("worldgen/structure_set/"+name+".json");
            if(settings.get("enabled").getAsBoolean()){
                write(root,"worldgen/structure_set/"+name,Map.of("placement",placement,
                    "structures",java.util.List.of(Map.of("structure","radiant_isles:"+name,"weight",1))));
            }else Files.deleteIfExists(set);
            var variants=new JsonArray();
            for(var variant:settings.getAsJsonObject("weights").entrySet()){
                String id=variant.getKey();
                if(name.equals("cherry_rest") || id.equals("lavacomplex") || name.equals("treerock") || name.equals("rocky_talus") || name.equals("floating_plants"))id="variants/"+id;
                var element=Map.of("element_type","minecraft:single_pool_element","projection","rigid",
                    "location","radiant_isles:"+id,"processors",name.equals("cache")?"radiant_isles:cache_weathering":"minecraft:empty");
                variants.add(Prepare.JSON.toJsonTree(Map.of("weight",variant.getValue(),"element",element)));
            }
            write(root,"worldgen/template_pool/sites/"+name,Map.of("fallback","minecraft:empty","elements",variants));
        }
    }
}
