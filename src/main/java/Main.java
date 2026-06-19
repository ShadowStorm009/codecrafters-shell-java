import java.io.File;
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

            List<String> tokens = parseArguments(cmd);
            if (tokens.isEmpty()) continue;

            String baseCmd = tokens.get(0);
            if (baseCmd.equals("exit")) break;
            else if (baseCmd.equals("type")) {
                // ... (Keep your existing type implementation)
            } else if (baseCmd.equals("echo")) {
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i < tokens.size(); i++) {
                    sb.append(tokens.get(i)).append(i < tokens.size() - 1 ? " " : "");
                }
                System.out.println(sb.toString());
            } else if (baseCmd.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            } else if (baseCmd.equals("cd")) {
                // ... (Keep your existing cd implementation)
            } else {
                // ... (Keep your existing ProcessBuilder implementation)
            }
        }
    }

    private static List<String> parseArguments(String cmd) {
        List<String> list = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean escaped = false; // Flag to track backslash state

        for (int i = 0; i < cmd.length(); i++) {
            char c = cmd.charAt(i);

            if (escaped) {
                // If we were just at a backslash, add the current char literally
                currentToken.append(c);
                escaped = false;
            } else if (c == '\\' && !inSingleQuotes) {
                // Handle backslash outside of single quotes
                escaped = true;
            } else if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
            } else if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
            } else if (Character.isWhitespace(c) && !inSingleQuotes && !inDoubleQuotes) {
                if (currentToken.length() > 0) {
                    list.add(currentToken.toString());
                    currentToken.setLength(0);
                }
            } else {
                currentToken.append(c);
            }
        }

        if (currentToken.length() > 0) {
            list.add(currentToken.toString());
        }
        return list;
    }
}