import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        while(true){
            Scanner sc = new Scanner(System.in);
            String cmd = sc.nextLine();
            
            if(cmd.equals("exit")){
                break;
            }
            
            System.out.print("$ ");
            if(cmd.contains("echo ")){
                System.out.println(cmd.substring(5));
            }

            System.out.println(cmd + ": command not found");
        }
        
    }
}
