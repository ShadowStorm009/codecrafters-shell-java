import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        String[] builtIns = {"type" , "exit" , "echo"};
        while(true){
            System.out.print("$ ");
            Scanner sc = new Scanner(System.in);
            String cmd = sc.nextLine();
            
            if(cmd.equals("exit")){
                break;
            }
            else if(cmd.contains("type ")){
                for(String x : builtIns){
                    if(cmd.substring(5).equals(x)){
                        System.out.println(cmd.substring(5) + " " + "is a shell builtin");
                    }
                    else{
                        System.out.println(cmd.substring(5) + ": command not found");
                    }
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
