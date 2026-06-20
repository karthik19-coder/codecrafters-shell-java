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

            // --- Updated Shell Command Tokenizer ---
            List<String> tokens = parseArguments(input);
            if (tokens.isEmpty()) {
                continue;
            }
            String command = tokens.get(0);
            // --------------------------------------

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

    // Helper to accurately handle single, double quotes, and mixed tokens
    private static List<String> parseArguments(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean hasContent = false; // Ensures empty quotes like "" or '' are explicitly collected

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (c == '\'' && !inDoubleQuotes) {
                // Toggle single quotes if we aren't wrapped in double quotes
                inSingleQuotes = !inSingleQuotes;
                hasContent = true;
            } else if (c == '"' && !inSingleQuotes) {
                // Toggle double quotes if we aren't wrapped in single quotes
                inDoubleQuotes = !inDoubleQuotes;
                hasContent = true;
            } else if (inSingleQuotes || inDoubleQuotes) {
                // Collect everything inside active quotes literally
                currentToken.append(c);
            } else if (Character.isWhitespace(c)) {
                // Space terminates an unquoted argument token context
                if (currentToken.length() > 0 || hasContent) {
                    tokens.add(currentToken.toString());
                    currentToken.setLength(0);
                    hasContent = false;
                }
            } else {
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