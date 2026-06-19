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

            // Parse the command line into tokens respecting single and double quotes
            List<String> tokens = parseArguments(cmd);
            if (tokens.isEmpty()) {
                continue;
            }
            
            String baseCmd = tokens.get(0);
            
            if(baseCmd.equals("exit")){
                break;
            }
            else if (baseCmd.equals("type")) {
                if (tokens.size() < 2) {
                    System.out.println("type: missing operand");
                    continue;
                }
                String targetCmd = tokens.get(1);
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
            else if(baseCmd.equals("echo")){
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i < tokens.size(); i++) {
                    sb.append(tokens.get(i));
                    if (i < tokens.size() - 1) {
                        sb.append(" ");
                    }
                }
                System.out.println(sb.toString());
            }
            else if(baseCmd.equals("pwd")){
                System.out.println(System.getProperty("user.dir"));
            }
            else if(baseCmd.equals("cd")){
                String targetPath = tokens.size() > 1 ? tokens.get(1) : "~";
                File directory;

                if (targetPath.equals("~")) {
                    String homeEnv = System.getenv("HOME");
                    directory = new File(homeEnv != null ? homeEnv : System.getProperty("user.home"));
                } 
                else if (targetPath.startsWith("/")) {
                    directory = new File(targetPath);
                } 
                else {
                    directory = new File(System.getProperty("user.dir"), targetPath);
                }
                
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
                        System.out.println(baseCmd + ": command not found");
                    }
                } else {
                    System.out.println(baseCmd + ": command not found");
                }
            }
        }
    }

    // Updated parser handling both Single (') and Double (") quoting contexts
    private static List<String> parseArguments(String cmd) {
        List<String> list = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean hasContent = false; 

        for (int i = 0; i < cmd.length(); i++) {
            char c = cmd.charAt(i);

            // Handle Single Quote state transitions
            if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                hasContent = true; 
            } 
            // Handle Double Quote state transitions
            else if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                hasContent = true;
            } 
            // Handle Spaces as argument delimiters (only when unquoted)
            else if (Character.isWhitespace(c) && !inSingleQuotes && !inDoubleQuotes) {
                if (currentToken.length() > 0 || hasContent) {
                    list.add(currentToken.toString());
                    currentToken.setLength(0);
                    hasContent = false;
                }
            } 
            // Append all literal content inside the token stream
            else {
                currentToken.append(c);
            }
        }

        if (currentToken.length() > 0 || hasContent) {
            list.add(currentToken.toString());
        }

        return list;
    }
}