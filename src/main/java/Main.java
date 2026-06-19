import java.io.File;
import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String[] builtIns = {"type" , "exit" , "echo", "pwd", "cd"};
        
        while(true){
            System.out.print("$ ");
            if (!sc.hasNextLine()) {
                break;
            }
            String cmd = sc.nextLine().trim();
            if (cmd.isEmpty()) {
                continue;
            }
            
            if(cmd.startsWith("exit")){
                break;
            }
            else if (cmd.startsWith("type ")) {
                String targetCmd = cmd.substring(5).trim();
                boolean found = false;

                for (String x : builtIns) {
                    if (targetCmd.equals(x)) {
                        found = true;
                        break;
                    }
                }

                if (found) {
                    System.out.println(targetCmd + " is a shell builtin");
                } else {
                    String pathEnv = System.getenv("PATH");
                    boolean foundExecutable = false;

                    if (pathEnv != null) {
                        String[] directories = pathEnv.split(File.pathSeparator);
                        for (String dir : directories) {
                            File file = new File(dir, targetCmd);
                            if (file.exists() && file.canExecute()) {
                                System.out.println(targetCmd + " is " + file.getAbsolutePath());
                                foundExecutable = true;
                                break; 
                            }
                        }
                    }

                    if (!foundExecutable) {
                        System.out.println(targetCmd + ": not found");
                    }
                }
            }
            else if(cmd.startsWith("echo ")){
                System.out.println(cmd.substring(5));
            }
            else if(cmd.equals("pwd")){
                System.out.println(System.getProperty("user.dir"));
            }
            // Updated cd block to robustly handle paths and format errors cleanly
            else if(cmd.startsWith("cd ")){
                String[] parts = cmd.split("\\s+", 2);
                String targetPath = parts.length > 1 ? parts[1] : "";
                
                File directory = new File(System.getProperty("user.dir"), targetPath);
                
                try {
                    File canonicalDir = directory.getCanonicalFile();
                    if (canonicalDir.exists() && canonicalDir.isDirectory()) {
                        System.setProperty("user.dir", canonicalDir.getAbsolutePath());
                    } else {
                        System.out.println("cd: " + targetPath + ": No such file or directory");
                    }
                } catch (Exception e) {
                    System.out.println("cd: " + targetPath + ": No such file or directory");
                }
            }
            else {
                String[] tokens = cmd.split("\\s+");
                String baseCmd = tokens[0];

                String pathEnv = System.getenv("PATH");
                boolean foundExecutable = false;

                if (pathEnv != null) {
                    String[] directories = pathEnv.split(File.pathSeparator);
                    for (String dir : directories) {
                        File file = new File(dir, baseCmd);
                        if (file.exists() && file.canExecute()) {
                            foundExecutable = true;
                            break; 
                        }
                    }
                }

                if (foundExecutable) {
                    try {
                        ProcessBuilder pb = new ProcessBuilder(tokens);
                        pb.directory(new File(System.getProperty("user.dir")));
                        pb.inheritIO(); 
                        Process process = pb.start();
                        process.waitFor();
                    } catch (Exception e) {
                        System.out.println(cmd + ": command not found");
                    }
                } else {
                    System.out.println(cmd + ": command not found");
                }
            }
        }
    }
}