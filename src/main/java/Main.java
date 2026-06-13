import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        Scanner sc = new Scanner(System.in);
        String[] builtIns = {"type" , "exit" , "echo"};
        while(true){
            System.out.print("$ ");
            String cmd = sc.nextLine();
            
            if(cmd.equals("exit")){
                break;
            }
            else if (cmd.startsWith("type ")) {
                String targetCmd = cmd.substring(5);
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
                    System.out.println(targetCmd + ": not found");
                }
            }


            else if(cmd.contains("echo ")){
                System.out.println(cmd.substring(5));
            }
            else{
                System.out.println(cmd + ": command not found");
            }
        }
        
    }
}
