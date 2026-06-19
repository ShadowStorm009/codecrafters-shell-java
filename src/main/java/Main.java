import java.io.File;
import java.io.PrintStream;
import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String[] builtIns = {"type", "exit", "echo", "pwd", "cd"};

        while (true) {
            System.out.print("$ ");
            if (!sc.hasNextLine()) break;
            String cmd = sc.nextLine().trim();
            if (cmd.isEmpty()) continue;

            // Parse the command line into tokens respecting all quote and escape states
            List<String> tokens = parseArguments(cmd);
            if (tokens.isEmpty()) continue;

            // --- REDIRECTION INTERCEPTION ---
            String redirectFile = null;
            int redirectIndex = -1;

            // Scan tokens from left to right to find '>' or '1>'
            for (int i = 0; i < tokens.size(); i++) {
                String token = tokens.get(i);
                if (token.equals(">") || token.equals("1>")) {
                    if (i + 1 < tokens.size()) {
                        redirectFile = tokens.get(i + 1);
                        redirectIndex = i;
                        break;
                    }
                }
            }

            // Save original stdout stream so we can restore it later
            PrintStream originalOut = System.out;

            // If redirection was found, slice out the operator and filename from tokens list
            if (redirectIndex != -1) {
                File file = new File(redirectFile);
                if (file.getParentFile() != null) {
                    file.getParentFile().mkdirs();
                }
                
                // Set up file print stream for builtins
                PrintStream fileOut = new PrintStream(file);
                System.setOut(fileOut);
                
                // Remove the redirection operator and filename from token list
                tokens.remove(redirectIndex + 1);
                tokens.remove(redirectIndex);
            }
            // --------------------------------

            String baseCmd = tokens.get(0);

            if (baseCmd.equals("exit")) {
                if (redirectIndex != -1) System.out.close();
                System.setOut(originalOut);
                break;
            } else if (baseCmd.equals("type")) {
                if (tokens.size() < 2) {
                    System.out.println("type: missing operand");
                    if (redirectIndex != -1) System.out.close();
                    System.setOut(originalOut);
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
            } else if (baseCmd.equals("echo")) {
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i < tokens.size(); i++) {
                    sb.append(tokens.get(i)).append(i < tokens.size() - 1 ? " " : "");
                }
                System.out.println(sb.toString());
            } else if (baseCmd.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            } else if (baseCmd.equals("cd")) {
                String targetPath = tokens.size() > 1 ? tokens.get(1) : "~";
                File directory;

                if (targetPath.equals("~")) {
                    String homeEnv = System.getenv("HOME");
                    directory = new File(homeEnv != null ? homeEnv : System.getProperty("user.home"));
                } else if (targetPath.startsWith("/")) {
                    directory = new File(targetPath);
                } else {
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
            } else {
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
                        // Create a separate command array for running the external program
                        List<String> originalTokens = new ArrayList<>(parseArguments(cmd));
                        if (redirectIndex != -1) {
                            originalTokens.remove(redirectIndex + 1);
                            originalTokens.remove(redirectIndex);
                        }

                        ProcessBuilder nativePb = new ProcessBuilder(originalTokens);
                        nativePb.directory(new File(System.getProperty("user.dir")));
                        
                        // Keep stderr tracking on terminal, route stdout to the requested path
                        nativePb.redirectError(ProcessBuilder.Redirect.INHERIT);
                        if (redirectIndex != -1) {
                            nativePb.redirectOutput(new File(redirectFile));
                        } else {
                            nativePb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                        }
                        
                        Process process = nativePb.start();
                        process.waitFor();
                    } catch (Exception e) {
                        System.out.println(baseCmd + ": command not found");
                    }
                } else {
                    System.out.println(baseCmd + ": command not found");
                }
            }

            // Always restore standard output stream back to terminal before starting next cycle
            if (redirectIndex != -1) {
                System.out.close();
            }
            System.setOut(originalOut);
        }
    }

    private static List<String> parseArguments(String cmd) {
        List<String> list = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean escaped = false;
        boolean hasContent = false; 

        for (int i = 0; i < cmd.length(); i++) {
            char c = cmd.charAt(i);

            if (escaped) {
                currentToken.append(c);
                escaped = false;
                hasContent = true;
            } else if (c == '\\') {
                if (inSingleQuotes) {
                    currentToken.append(c);
                    hasContent = true;
                } else if (inDoubleQuotes) {
                    char next = (i + 1 < cmd.length()) ? cmd.charAt(i + 1) : '\0';
                    if (next == '$' || next == '`' || next == '"' || next == '\\' || next == '\n') {
                        escaped = true;
                    } else {
                        currentToken.append(c);
                        hasContent = true;
                    }
                } else {
                    escaped = true;
                }
            } else if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                hasContent = true;
            } else if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                hasContent = true;
            } else if (Character.isWhitespace(c) && !inSingleQuotes && !inDoubleQuotes) {
                if (currentToken.length() > 0 || hasContent) {
                    list.add(currentToken.toString());
                    currentToken.setLength(0);
                    hasContent = false;
                }
            } else {
                currentToken.append(c);
                hasContent = true;
            }
        }

        if (currentToken.length() > 0 || hasContent) {
            list.add(currentToken.toString());
        }

        return list;
    }
}