import java.io.File;
import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        // Added "cd" to the built-in commands list
        String[] builtIns = {"type" , "exit" , "echo", "pwd", "cd"};
        
        while(true){
            System.out.print("$ ");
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
            // Implementation for the cd builtin command (handling absolute paths)
            else if(cmd.startsWith("cd ")){
                String targetPath = cmd.substring(3).trim();
                File directory = new File(targetPath);
                
                if (directory.exists() && directory.isDirectory()) {
                    // Update the system property so System.getProperty("user.dir") returns the new path
                    System.setProperty("user.dir", directory.getAbsolutePath());
                } else {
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
                        
                        // Set the working directory for the external process to match the shell's active directory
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