import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;
import java.io.*;

/** Single-file JDK entry point. Run from the extracted repository root. */
class Launcher {
    public static void main(String[] args) {
        try { run(args); }
        catch(Exception e){System.err.println("BUILD FAILED: No new verified JAR exported. "+e.getMessage());e.printStackTrace();System.exit(1);}
    }
    static void run(String[] args) throws Exception {
        Properties selection=new Properties();
        Path selected=Path.of("build-selection.properties");
        if(Files.exists(selected))try(var in=Files.newBufferedReader(selected)){selection.load(in);}
        int required=Integer.parseInt(selection.getProperty("targetJava","25"));
        if(Runtime.version().feature()!=required || javax.tools.ToolProvider.getSystemJavaCompiler()==null)
            throw new IllegalStateException("Install JDK "+required+"; see START-HERE.html.");
        if(Boolean.parseBoolean(selection.getProperty("acknowledgeUnsupported","false")))
            System.out.println("UNOFFICIAL TARGET: successful compilation does not guarantee runtime compatibility or save integrity. Back up worlds.");
        for(String file:List.of("gradle/wrapper/gradle-wrapper.jar","gradle/wrapper/gradle-wrapper.properties",
                "gradlew","gradlew.bat","settings.gradle","build.gradle","config/schema/settings.json","core","editions"))
            if(!Files.exists(Path.of(file)))throw new IOException("Missing "+file+"; extract the whole archive.");
        String id=args.length>0?args[0]:selection.getProperty("edition","");
        if(selection.containsKey("edition")&&!id.equals(selection.getProperty("edition")))throw new IllegalArgumentException("This kit selects "+selection.getProperty("edition"));
        if(id.isEmpty()){
            System.out.print("Edition (vanilla or chocolate): ");
            id=new BufferedReader(new InputStreamReader(System.in)).readLine();
        }
        if(!List.of("vanilla","chocolate").contains(id))throw new IllegalArgumentException("Expected vanilla or chocolate.");
        boolean win=File.separatorChar=='\\';
        var receipt=Path.of("build","receipts",id+".txt");
        Files.deleteIfExists(receipt);
        var command=new ArrayList<>(win?List.of("cmd.exe","/d","/c","gradlew.bat"):List.of("sh","./gradlew"));
        command.addAll(List.of("build"+Character.toUpperCase(id.charAt(0))+id.substring(1),
                "--rerun-tasks","--no-build-cache","--console=plain","-PbuildReceipt=true"));
        for(String key:List.of("minecraftTarget","targetJava","targetLoader","targetApi","targetLoom","acknowledgeUnsupported"))
            if(selection.containsKey(key))command.add("-P"+key+"="+selection.getProperty(key));
        // Explicit offline diagnostic path, never used for ordinary public builds.
        String resolved=System.getenv("RADIANITE_RESOLVED_LIBRARIES");
        if(resolved!=null&&!resolved.isBlank())command.addAll(List.of("-PresolvedLibraries="+resolved,"--offline"));
        Path log=Path.of("build-"+id+".log").toAbsolutePath();
        System.out.println("Checking the profile and compiling. Internet may be required. Log: "+log);
        var worker=new ProcessBuilder(command).redirectErrorStream(true);
        worker.environment().put("JAVA_HOME",System.getProperty("java.home"));
        var proc=worker.start();
        try(var in=proc.inputReader();var out=Files.newBufferedWriter(log)){
            for(String line;(line=in.readLine())!=null;){if(!line.startsWith("BUILD SUCCESSFUL"))System.out.println(line);out.write(line);out.newLine();}
        }
        if(proc.waitFor()!=0 || !Files.exists(receipt))
            throw new IOException("No verified new JAR exported. Check profile, JDK, network and dependencies in "+log);
        Path file=Path.of(Files.readString(receipt));
        try(var zip=new ZipFile(file.toFile())){
            if(zip.getEntry("fabric.mod.json")==null || zip.getEntry("radianite-build.json")==null)
                throw new IOException("Missing mod metadata; no new JAR exported.");
        }
        Path dir=Files.createDirectories(Path.of("output")).toAbsolutePath();
        var result=Files.copy(file,dir.resolve(file.getFileName()),StandardCopyOption.REPLACE_EXISTING);
        if(Files.mismatch(file,result)!=-1)throw new IOException("Output verification failed.");
        System.out.println("BUILD SUCCESSFUL: "+result);
        System.out.println("Install this JAR and matching Fabric API with the selected Fabric Loader. Use one Radianite edition only.");
        if(!win && System.getenv("DISPLAY")!=null)try{new ProcessBuilder(System.getProperty("os.name").contains("Mac")?"open":"xdg-open",dir.toString()).start();}catch(IOException ignored){}
        if(System.getProperty("os.name").contains("Mac") && System.getenv("DISPLAY")==null)try{new ProcessBuilder("open",dir.toString()).start();}catch(IOException ignored){}
        if(win)try{new ProcessBuilder("explorer.exe",dir.toString()).start();}catch(IOException ignored){}
    }
}
