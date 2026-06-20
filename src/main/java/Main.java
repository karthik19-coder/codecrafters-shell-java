import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            List<String> tokens = parseArguments(input);
            if (tokens.isEmpty()) {
                continue;
            }
            String command = tokens.get(0);

            // Handle the exit builtin
            if (command.equals("exit")) {
                break;
            }

            // Handle the echo builtin
            if (command.equals("echo")) {
                List<String> argsList = tokens.subList(1, tokens.size());
                System.out.println(String.join(" ", argsList));
                continue;
            }

            // Handle the pwd builtin
            if (command.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
                continue;
            }

            // Handle the cd builtin
            if (command.equals("cd")) {
                String targetDir = tokens.size() > 1 ? tokens.get(1) : "~";
                Path path;

                if (targetDir.equals("~")) {
                    String homeDir = System.getenv("HOME");
                    if (homeDir == null) {
                        homeDir = System.getProperty("user.home");
                    }
                    path = Paths.get(homeDir);
                } else {
                    path = Paths.get(targetDir);
                    if (!path.isAbsolute()) {
                        path = Paths.get(System.getProperty("user.dir")).resolve(path).normalize();
                    } else {
                        path = path.normalize();
                    }
                }

                if (Files.exists(path) && Files.isDirectory(path)) {
                    System.setProperty("user.dir", path.toAbsolutePath().toString());
                } else {
                    System.out.println("cd: " + targetDir + ": No such file or directory");
                }
                continue;
            }

            // Handle the type builtin
            if (command.equals("type")) {
                if (tokens.size() < 2) {
                    continue;
                }
                String arg = tokens.get(1);

                if (arg.equals("echo") || arg.equals("exit") || arg.equals("type") || arg.equals("pwd")
                        || arg.equals("cd")) {
                    System.out.println(arg + " is a shell builtin");
                    continue;
                }

                String executablePath = findInPath(arg);
                if (executablePath != null) {
                    System.out.println(arg + " is " + executablePath);
                } else {
                    System.out.println(arg + ": not found");
                }
                continue;
            }

            // Handle external command execution
            String executablePath = findInPath(command);
            if (executablePath != null) {
                ProcessBuilder pb = new ProcessBuilder(tokens);
                pb.directory(new File(System.getProperty("user.dir")));
                pb.inheritIO();
                Process process = pb.start();
                process.waitFor();
            } else {
                System.out.println(command + ": command not found");
            }
        }
    }

    // Command-line state machine tokenizer with double-quoted backslash parsing
    private static List<String> parseArguments(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean hasContent = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            // 1. Handle backslashes outside of all quotes
            if (c == '\\' && !inSingleQuotes && !inDoubleQuotes) {
                if (i + 1 < input.length()) {
                    currentToken.append(input.charAt(i + 1));
                    hasContent = true;
                    i++;
                }
            }
            // 2. Toggle single quotes if not inside double quotes
            else if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                hasContent = true;
            }
            // 3. Toggle double quotes if not inside single quotes
            else if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                hasContent = true;
            }
            // 4. --- UPDATED: Handle backslashes inside double quotes ---
            else if (inDoubleQuotes && c == '\\') {
                if (i + 1 < input.length()) {
                    char nextChar = input.charAt(i + 1);
                    // Only escape specific characters: ", \, $, `, and newline
                    if (nextChar == '"' || nextChar == '\\' || nextChar == '$' || nextChar == '`') {
                        currentToken.append(nextChar);
                        i++; // Consume the escaped character
                    } else {
                        // Treat the backslash literally if it precedes any other character
                        currentToken.append(c);
                    }
                    hasContent = true;
                } else {
                    currentToken.append(c);
                    hasContent = true;
                }
            }
            // 5. While single or double quotes are open, treat everything else literally
            else if (inSingleQuotes || inDoubleQuotes) {
                currentToken.append(c);
            }
            // 6. Handle whitespace parameter boundaries outside quotes
            else if (Character.isWhitespace(c)) {
                if (currentToken.length() > 0 || hasContent) {
                    tokens.add(currentToken.toString());
                    currentToken.setLength(0);
                    hasContent = false;
                }
            }
            // 7. General character accumulation
            else {
                currentToken.append(c);
            }
        }

        if (currentToken.length() > 0 || hasContent) {
            tokens.add(currentToken.toString());
        }

        return tokens;
    }

    private static String findInPath(String command) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv != null) {
            String[] directories = pathEnv.split(File.pathSeparator);
            for (String dir : directories) {
                Path filePath = Paths.get(dir, command);
                if (Files.exists(filePath) && Files.isExecutable(filePath)) {
                    return filePath.toAbsolutePath().toString();
                }
            }
        }
        return null;
    }
}