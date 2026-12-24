package fr.lotaku.radiantisles.world;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Properties;
import java.util.TreeMap;

/** Immutable build-profile data packaged inside this mod JAR. Not an external runtime config. */
final class TuningResource {
    private final TreeMap<String,String> values = new TreeMap<>();

    TuningResource(int expectedCount) {
        try (InputStream stream = TuningResource.class.getResourceAsStream("/radianite-tuning.properties")) {
            if (stream == null) throw new IllegalStateException("Radianite tuning resource missing");
            var p = new Properties();
            p.load(stream);
            for (String key : p.stringPropertyNames()) values.put(key, p.getProperty(key));
            if (values.size() != expectedCount || !"1".equals(values.get("schemaVersion")))
                throw new IllegalStateException("Radianite tuning schema mismatch");
        } catch (Exception ex) { throw new IllegalStateException("Cannot load packaged Radianite tuning", ex); }
    }

    private String value(String key) {
        String v = values.get(key);
        if (v == null) throw new IllegalStateException("Missing tuning: " + key);
        return v;
    }
    int number(String key) { return Integer.parseInt(value(key)); }
    boolean flag(String key) {
        String v = value(key);
        if (!v.equals("true") && !v.equals("false")) throw new IllegalStateException("Invalid flag: "+key);
        return Boolean.parseBoolean(v);
    }
    String string(String key) {
        String v=value(key);
        if (!v.matches("\"[a-zA-Z0-9_+-]+\"")) throw new IllegalStateException("Invalid enum: "+key);
        return v.substring(1,v.length()-1);
    }
    private static String hash(TreeMap<String,String> map) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(map.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }
    String fingerprint() { return hash(values); }
    String worldHash() {
        var world=new TreeMap<>(values);
        world.keySet().removeIf(k->k.startsWith("maps.")||k.startsWith("mobs.")||k.startsWith("ember.")||k.startsWith("gameplay."));
        return hash(world);
    }
}
