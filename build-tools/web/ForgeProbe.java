import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;
public class ForgeProbe {
    public static void main(String[] args) throws Exception {
        var c=Class.forName("fr.lotaku.radiantisles.world.BuildTuning");
        try(var z=new ZipFile(args[0])) {
            var p=new Properties();
            try(var in=z.getInputStream(z.getEntry("radianite-tuning.properties"))) { p.load(in); }
            for(String k:p.stringPropertyNames()) {
                var f=c.getField(k.toUpperCase(Locale.ROOT).replace('.','_'));
                String expected=p.getProperty(k), actual=String.valueOf(f.get(null));
                if(f.getType()==String.class)actual="\""+actual+"\"";
                if(!expected.equals(actual))throw new AssertionError(k+" expected "+expected+" got "+actual);
            }
            if(!c.getField("FINGERPRINT").get(null).equals(args[1]) || !c.getField("WORLD_KEY").get(null).equals(args[2]))
                throw new AssertionError("Fingerprint/world key");
            if(!c.getField("OFFICIAL").get(null).equals(Boolean.valueOf(args[3])))
                throw new AssertionError("Official profile flag");
            System.out.println("PASS JVM actual fields: "+p.size());
        }
    }
}
