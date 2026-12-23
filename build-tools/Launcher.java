import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;
import java.io.*;

/** Single-file JDK entry point. Run from the extracted repository root. */
class Launcher {
    public static void main(String[] args) throws Exception {
        if(Runtime.version().feature()!=25)throw new IllegalStateException("Select JDK 25; see START-HERE.html.");
        for(String file:List.of("gradle/wrapper/gradle-wrapper.jar","gradle/wrapper/gradle-wrapper.properties",
                "gradlew","gradlew.bat","settings.gradle","build.gradle","config/schema/settings.json","core","editions"))
            if(!Files.exists(Path.of(file)))throw new IOException("Missing "+file+"; extract the whole archive.");
        String id=args.length>0?args[0]:"";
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
        Path log=Path.of("build-"+id+".log").toAbsolutePath();
        System.out.println("Checking the profile and compiling. Internet may be required. Log: "+log);
        var proc=new ProcessBuilder(command).redirectErrorStream(true).start();
        try(var in=proc.inputReader();var out=Files.newBufferedWriter(log)){
            for(String line;(line=in.readLine())!=null;){System.out.println(line);out.write(line);out.newLine();}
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
        System.out.println("Build complete: "+result);
        if(win)try{new ProcessBuilder("explorer.exe",dir.toString()).start();}catch(IOException ignored){}
    }
}
