import java.io.File;
import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String[] builtIns = {"type" , "exit" , "echo"};
        
        while(true){
            System.out.print("$ ");
            String cmd = sc.nextLine();
            
            if(cmd.startsWith("exit")){
                break;
            }
            else if (cmd.startsWith("type ")) {
                String targetCmd = cmd.substring(5).trim();
                boolean foundBuiltin = false;

                // 1. Check if it's a built-in command
                for (String x : builtIns) {
                    if (targetCmd.equals(x)) {
                        foundBuiltin = true;
                        break;
                    }
                }

                if (foundBuiltin) {
                    System.out.println(targetCmd + " is a shell builtin");
                } else {
                    // 2. Search for the executable in the PATH environment variable
                    String pathEnv = System.getenv("PATH");
                    boolean foundExecutable = false;

                    if (pathEnv != null) {
                        // Use File.pathSeparator to handle both Linux/macOS (:) and Windows (;)
                        String[] directories = pathEnv.split(File.pathSeparator);
                        
                        for (String dir : directories) {
                            File file = new File(dir, targetCmd);
                            // Check if the file exists and is an executable program
                            if (file.exists() && file.canExecute()) {
                                System.out.println(targetCmd + " is " + file.getAbsolutePath());
                                foundExecutable = true;
                                break; 
                            }
                        }
                    }

                    // 3. If neither built-in nor executable is found
                    if (!foundExecutable) {
                        System.out.println(targetCmd + ": not found");
                    }
                }
            }
            else if(cmd.startsWith("echo ")){
                System.out.println(cmd.substring(5));
            }
            else{
                System.out.println(cmd + ": command not found");
            }
        }
    }
}