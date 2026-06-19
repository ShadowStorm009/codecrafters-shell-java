import java.io.File;
import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String[] builtIns = {"type" , "exit" , "echo"};
        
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
                    // Your exact PATH lookup logic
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
            else {
                // Your fallback block: Split the full command string into an array for ProcessBuilder
                String[] tokens = cmd.split("\\s+");
                String baseCmd = tokens[0]; // This is the program name (e.g., custom_exe_1234)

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
                        // Pass the array of tokens directly so Arg #0 matches the command name
                        ProcessBuilder pb = new ProcessBuilder(tokens);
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