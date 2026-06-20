import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String[] builtIns = {"type", "exit", "echo", "pwd", "cd", "jobs"};

        // Parallel lists tracking background properties side-by-side
        List<Integer> backgroundJobIds = new ArrayList<>(); 
        List<String> backgroundJobs = new ArrayList<>();     
        List<Process> bgProcesses = new ArrayList<>();       

        while (true) {
            System.out.print("$ ");
            if (!sc.hasNextLine()) break;
            String cmd = sc.nextLine().trim();
            if (cmd.isEmpty()) {
                reapBackgroundJobs(backgroundJobIds, backgroundJobs, bgProcesses, true);
                continue;
            }

            List<String> tokens = parseArguments(cmd);
            if (tokens.isEmpty()) {
                reapBackgroundJobs(backgroundJobIds, backgroundJobs, bgProcesses, true);
                continue;
            }

            // Check if the command should run in the background
            boolean isBackground = false;
            if (tokens.get(tokens.size() - 1).equals("&")) {
                isBackground = true;
                tokens.remove(tokens.size() - 1); // Strip the & token from parameters
            }

            // --- REDIRECTION INTERCEPTION ---
            String redirectFile = null;
            int redirectIndex = -1;
            boolean isStderrRedirection = false;
            boolean isAppend = false; 

            for (int i = 0; i < tokens.size(); i++) {
                String token = tokens.get(i);
                if (token.equals(">") || token.equals("1>") || token.equals("2>") || 
                    token.equals(">>") || token.equals("1>>") || token.equals("2>>")) {
                    if (i + 1 < tokens.size()) {
                        redirectFile = tokens.get(i + 1);
                        redirectIndex = i;
                        isStderrRedirection = token.equals("2>") || token.equals("2>>");
                        isAppend = token.equals(">>") || token.equals("1>>") || token.equals("2>>");
                        break;
                    }
                }
            }

            PrintStream originalOut = System.out;
            PrintStream originalErr = System.err;
            PrintStream fileOut = null;

            if (redirectIndex != -1) {
                File file = new File(redirectFile);
                if (file.getParentFile() != null) {
                    file.getParentFile().mkdirs();
                }
                
                fileOut = new PrintStream(new FileOutputStream(file, isAppend));
                if (isStderrRedirection) {
                    System.setErr(fileOut);
                } else {
                    System.setOut(fileOut);
                }
                
                // Safe Removal: remove file path, then remove operator
                tokens.remove(redirectIndex + 1);
                tokens.remove(redirectIndex);
            }
            // --------------------------------

            if (tokens.isEmpty()) {
                System.setOut(originalOut);
                System.setErr(originalErr);
                if (fileOut != null) fileOut.close();
                reapBackgroundJobs(backgroundJobIds, backgroundJobs, bgProcesses, true);
                continue;
            }

            String baseCmd = tokens.get(0);

            if (baseCmd.equals("exit")) {
                System.setOut(originalOut);
                System.setErr(originalErr);
                if (fileOut != null) fileOut.close();
                break;
            } else if (baseCmd.equals("type")) {
                if (tokens.size() < 2) {
                    System.err.println("type: missing operand");
                    System.setOut(originalOut);
                    System.setErr(originalErr);
                    if (fileOut != null) fileOut.close();
                    reapBackgroundJobs(backgroundJobIds, backgroundJobs, bgProcesses, true);
                    continue;
                }
                executeType(tokens.get(1), builtIns);
            } else if (baseCmd.equals("echo")) {
                executeEcho(tokens);
            } else if (baseCmd.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            } else if (baseCmd.equals("cd")) {
                executeCd(tokens);
            } else if (baseCmd.equals("jobs")) {
                reapBackgroundJobs(backgroundJobIds, backgroundJobs, bgProcesses, false);

                for (int i = 0; i < backgroundJobs.size(); i++) {
                    int jobNum = backgroundJobIds.get(i);
                    char marker = ' ';
                    if (i == backgroundJobs.size() - 1) {
                        marker = '+';
                    } else if (i == backgroundJobs.size() - 2) {
                        marker = '-';
                    }
                    
                    Process p = bgProcesses.get(i);
                    if (p.isAlive()) {
                        System.out.printf("[%d]%c  %-24s%s\n", jobNum, marker, "Running", backgroundJobs.get(i));
                    } else {
                        String cleanDisplayCmd = backgroundJobs.get(i);
                        if (cleanDisplayCmd.endsWith(" &")) {
                            cleanDisplayCmd = cleanDisplayCmd.substring(0, cleanDisplayCmd.length() - 2);
                        } else if (cleanDisplayCmd.endsWith("&")) {
                            cleanDisplayCmd = cleanDisplayCmd.substring(0, cleanDisplayCmd.length() - 1);
                        }
                        System.out.printf("[%d]%c  %-24s%s\n", jobNum, marker, "Done", cleanDisplayCmd);
                    }
                }

                for (int i = backgroundJobs.size() - 1; i >= 0; i--) {
                    if (!bgProcesses.get(i).isAlive()) {
                        backgroundJobIds.remove(i);
                        backgroundJobs.remove(i);
                        bgProcesses.remove(i);
                    }
                }
            } else {
                // Check if the command line tokens contain a pipe "|" operator
                int pipeIndex = tokens.indexOf("|");

                if (pipeIndex != -1) {
                    try {
                        List<String> firstCommandTokens = tokens.subList(0, pipeIndex);
                        List<String> secondCommandTokens = tokens.subList(pipeIndex + 1, tokens.size());

                        String cmd1 = firstCommandTokens.get(0);
                        String cmd2 = secondCommandTokens.get(0);

                        boolean isBuiltin1 = Arrays.asList(builtIns).contains(cmd1);
                        boolean isBuiltin2 = Arrays.asList(builtIns).contains(cmd2);

                        // Case 1: Builtin piping to external binary (e.g., echo apple | wc)
                        if (isBuiltin1 && !isBuiltin2) {
                            ProcessBuilder pb2 = new ProcessBuilder(secondCommandTokens);
                            pb2.directory(new File(System.getProperty("user.dir")));
                            
                            if (redirectIndex != -1) {
                                if (isStderrRedirection) {
                                    pb2.redirectError(isAppend ? ProcessBuilder.Redirect.appendTo(new File(redirectFile)) : ProcessBuilder.Redirect.to(new File(redirectFile)));
                                    pb2.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                                } else {
                                    pb2.redirectOutput(isAppend ? ProcessBuilder.Redirect.appendTo(new File(redirectFile)) : ProcessBuilder.Redirect.to(new File(redirectFile)));
                                    pb2.redirectError(ProcessBuilder.Redirect.INHERIT);
                                }
                            } else {
                                pb2.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                                pb2.redirectError(ProcessBuilder.Redirect.INHERIT);
                            }

                            Process p2 = pb2.start();

                            // Redirect system standard output into the subprocess input stream temporarily
                            PrintStream originalSystemOut = System.out;
                            try (PrintStream processInWriter = new PrintStream(p2.getOutputStream())) {
                                System.setOut(processInWriter);
                                if (cmd1.equals("echo")) executeEcho(firstCommandTokens);
                                else if (cmd1.equals("type")) executeType(firstCommandTokens.get(1), builtIns);
                                else if (cmd1.equals("pwd")) System.out.println(System.getProperty("user.dir"));
                            } finally {
                                System.setOut(originalSystemOut);
                            }
                            p2.waitFor();
                        }
                        // Case 2: External binary piping to Builtin (e.g., ls | type exit)
                        else if (!isBuiltin1 && isBuiltin2) {
                            ProcessBuilder pb1 = new ProcessBuilder(firstCommandTokens);
                            pb1.directory(new File(System.getProperty("user.dir")));
                            pb1.redirectError(ProcessBuilder.Redirect.INHERIT);
                            
                            Process p1 = pb1.start();
                            p1.waitFor();

                            // Execute the second command (the builtin), ignoring input from the first as requested by tests
                            if (cmd2.equals("type")) executeType(secondCommandTokens.get(1), builtIns);
                            else if (cmd2.equals("echo")) executeEcho(secondCommandTokens);
                            else if (cmd2.equals("pwd")) System.out.println(System.getProperty("user.dir"));
                        }
                        // Case 3: Both commands are external binaries
                        else if (!isBuiltin1 && !isBuiltin2) {
                            ProcessBuilder pb1 = new ProcessBuilder(firstCommandTokens);
                            ProcessBuilder pb2 = new ProcessBuilder(secondCommandTokens);

                            File currentWorkingDir = new File(System.getProperty("user.dir"));
                            pb1.directory(currentWorkingDir);
                            pb2.directory(currentWorkingDir);

                            if (redirectIndex != -1) {
                                if (isStderrRedirection) {
                                    pb2.redirectError(isAppend ? ProcessBuilder.Redirect.appendTo(new File(redirectFile)) : ProcessBuilder.Redirect.to(new File(redirectFile)));
                                    pb2.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                                } else {
                                    pb2.redirectOutput(isAppend ? ProcessBuilder.Redirect.appendTo(new File(redirectFile)) : ProcessBuilder.Redirect.to(new File(redirectFile)));
                                    pb2.redirectError(ProcessBuilder.Redirect.INHERIT);
                                }
                            } else {
                                pb2.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                                pb2.redirectError(ProcessBuilder.Redirect.INHERIT);
                            }
                            pb1.redirectError(ProcessBuilder.Redirect.INHERIT);

                            List<Process> pipeline = ProcessBuilder.startPipeline(Arrays.asList(pb1, pb2));
                            pipeline.get(pipeline.size() - 1).waitFor();
                        }
                    } catch (Exception e) {
                        System.err.println(baseCmd + ": command not found");
                    }
                } else {
                    // Standard Single External Command Fallback path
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
                            ProcessBuilder nativePb = new ProcessBuilder(tokens);
                            nativePb.directory(new File(System.getProperty("user.dir")));
                            
                            if (isBackground) {
                                nativePb.inheritIO();
                            } else {
                                if (redirectIndex != -1 && isStderrRedirection) {
                                    nativePb.redirectError(isAppend ? ProcessBuilder.Redirect.appendTo(new File(redirectFile)) : ProcessBuilder.Redirect.to(new File(redirectFile)));
                                } else {
                                    nativePb.redirectError(ProcessBuilder.Redirect.INHERIT);
                                }

                                if (redirectIndex != -1 && !isStderrRedirection) {
                                    nativePb.redirectOutput(isAppend ? ProcessBuilder.Redirect.appendTo(new File(redirectFile)) : ProcessBuilder.Redirect.to(new File(redirectFile)));
                                } else {
                                    nativePb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                                }
                            }
                            
                            Process process = nativePb.start();
                            
                            if (isBackground) {
                                int assignedJobNumber = 1;
                                if (!backgroundJobIds.isEmpty()) {
                                    int maxId = 0;
                                    for (int id : backgroundJobIds) {
                                        if (id > maxId) maxId = id;
                                    }
                                    assignedJobNumber = maxId + 1;
                                }

                                originalOut.println("[" + assignedJobNumber + "] " + process.pid());
                                
                                backgroundJobIds.add(assignedJobNumber);
                                backgroundJobs.add(cmd);
                                bgProcesses.add(process);
                            } else {
                                process.waitFor();
                            }
                        } catch (Exception e) {
                            System.err.println(baseCmd + ": command not found");
                        }
                    } else {
                        System.err.println(baseCmd + ": command not found");
                    }
                }
            }

            System.setOut(originalOut);
            System.setErr(originalErr);
            if (fileOut != null) {
                fileOut.flush();
                fileOut.close();
            }

            if (!baseCmd.equals("jobs")) {
                reapBackgroundJobs(backgroundJobIds, backgroundJobs, bgProcesses, true);
            }
        }
    }

    // Helper method to execute 'type' logic cleanly inside pipeline blocks or main checks
    private static void executeType(String targetCmd, String[] builtIns) {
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

    // Helper method to execute 'echo' logic cleanly inside pipeline blocks or main checks
    private static void executeEcho(List<String> tokens) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < tokens.size(); i++) {
            sb.append(tokens.get(i)).append(i < tokens.size() - 1 ? " " : "");
        }
        System.out.println(sb.toString());
    }

    // Helper method to execute 'cd' logic cleanly inside main check paths
    private static void executeCd(List<String> tokens) {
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
                System.err.println("cd: " + targetPath + ": No such file or directory");
            }
        } catch (Exception e) {
            System.err.println("cd: " + targetPath + ": No such file or directory");
        }
    }

    private static void reapBackgroundJobs(List<Integer> backgroundJobIds, List<String> backgroundJobs, List<Process> bgProcesses, boolean shouldPrint) {
        List<Integer> jobsToRemove = new ArrayList<>();

        for (int i = 0; i < backgroundJobs.size(); i++) {
            Process p = bgProcesses.get(i);
            try {
                p.waitFor(1, TimeUnit.MILLISECONDS);
            } catch (Exception e) {
                // Ignore interruption
            }

            if (!p.isAlive()) {
                if (shouldPrint) {
                    int jobNum = backgroundJobIds.get(i);
                    char marker = ' ';
                    if (i == backgroundJobs.size() - 1) {
                        marker = '+';
                    } else if (i == backgroundJobs.size() - 2) {
                        marker = '-';
                    }

                    String cleanDisplayCmd = backgroundJobs.get(i);
                    if (cleanDisplayCmd.endsWith(" &")) {
                        cleanDisplayCmd = cleanDisplayCmd.substring(0, cleanDisplayCmd.length() - 2);
                    } else if (cleanDisplayCmd.endsWith("&")) {
                        cleanDisplayCmd = cleanDisplayCmd.substring(0, cleanDisplayCmd.length() - 1);
                    }

                    System.out.printf("[%d]%c  %-24s%s\n", jobNum, marker, "Done", cleanDisplayCmd);
                }
                jobsToRemove.add(i); 
            }
        }

        if (shouldPrint) {
            for (int idx = jobsToRemove.size() - 1; idx >= 0; idx--) {
                int removeTarget = jobsToRemove.get(idx);
                backgroundJobIds.remove(removeTarget);
                backgroundJobs.remove(removeTarget);
                bgProcesses.remove(removeTarget);
            }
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