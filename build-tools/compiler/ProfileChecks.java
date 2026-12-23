import java.nio.file.*;
import com.google.gson.*;

public final class ProfileChecks {
    public static void main(String[] args) throws Exception {
        Path dir=Path.of(args[1]);
        Files.createDirectories(dir);
        var spec=Prepare.JSON.fromJson("""
            {"type":"object","fields":{"sample":{"type":"list","items":{"type":"range","items":{"type":"decimal","min":0,"max":5,"step":0.5}}}}}
            """,JsonObject.class);
        Values.validate("fixture",spec,JsonParser.parseString("{\"sample\":[[0.5,2.0]]}"));
        try{
            Values.validate("fixture",spec,JsonParser.parseString("{\"sample\":[[3.0,1.0]]}"));
            throw new AssertionError("Reversed range accepted");
        }catch(IllegalArgumentException expected){ /* expected validation failure */ }
        var source=Path.of(args[0],"config","presets",args[2]+".json");
        var profile=Prepare.load(source);
        var test=dir.resolve("case.json");
        args[5]=test.toString();
        for(String invalid:new String[]{"unknown","wrongEdition","oldSchema","outOfRange","invalidType","foreignKey","sunken","duplicate"}){
            var copy=profile.deepCopy();
            var pairs=copy.getAsJsonObject("parameters");
            switch(invalid){
                case "unknown" -> pairs.addProperty("layout.hidden",42);
                case "wrongEdition" -> copy.addProperty("edition","cinnamon");
                case "oldSchema" -> copy.addProperty("schemaVersion",0);
                case "outOfRange" -> pairs.addProperty("villages.slope",99);
                case "invalidType" -> pairs.addProperty("villages.adaptive","true");
                case "foreignKey" -> pairs.addProperty(args[2].equals("vanilla")?"gameplay.clericHealing":"other.enabled",true);
                case "sunken" -> pairs.addProperty("world.minY",-101);
                case "duplicate" -> {}
            }
            String text=copy.toString();
            Files.writeString(test, invalid.equals("duplicate")?text.replaceFirst("\\{","{\"format\":1,"):text);
            try { Prepare.main(args); throw new AssertionError("Accepted "+invalid); }
            catch(IllegalArgumentException expected){System.out.println("Rejected "+invalid+": "+expected.getMessage());}
        }
        profile.getAsJsonObject("parameters").addProperty("villages.slope",3);
        Files.writeString(test,profile.toString());
        Prepare.main(args);
        var meta=Prepare.load(dir.resolve("resources/radianite-build.json"));
        Prepare.require(meta,"type","custom");
        Prepare.require(Prepare.load(dir.resolve("resources/radianite-config.json")).getAsJsonObject("villages"),"slope",3);
    }
}
