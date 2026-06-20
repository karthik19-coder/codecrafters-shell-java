import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        PrintStream originalOut = System.out;

        while (true) {
            // Always ensure stdout is reset back to terminal before prompting
            System.setOut(originalOut);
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

            // --- REDIRECTION HANDLING ---
            String outputFile = null;
            int redirectIndex = -1;

            for (int i = 0; i < tokens.size(); i++) {
                if (tokens.get(i).equals(">") || tokens.get(i).equals("1>")) {
                    redirectIndex = i;
                    if (i + 1 < tokens.size()) {
                        outputFile = tokens.get(i + 1);
                    }
                    break;
                }
            }

            // If a redirection operator is present, truncate tokens to isolate the command
            // & args
            if (redirectIndex != -1) {
                tokens = new ArrayList<>(tokens.subList(0, redirectIndex));
            }

            if (tokens.isEmpty()) {
                continue;
            }

            String command = tokens.get(0);
            FileOutputStream fos = null;

            // Redirect local Java System.out for builtins if needed
            if (outputFile != null) {
                File file = new File(outputFile);
                // Ensure parent paths exist
                if (file.getParentFile() != null) {
                    file.getParentFile().mkdirs();
                }
                fos = new FileOutputStream(file);
                System.setOut(new PrintStream(fos));
            }
            // -----------------------------

            try {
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

                    if (outputFile != null) {
                        // Close our local file stream to allow external process to bind cleanly
                        if (fos != null)
                            fos.close();

                        pb.redirectOutput(new File(outputFile));
                        pb.redirectError(ProcessBuilder.Redirect.INHERIT); // Keep stderr pointing to terminal
                    } else {
                        pb.inheritIO();
                    }

                    Process process = pb.start();
                    process.waitFor();
                } else {
                    System.out.println(command + ": command not found");
                }
            } finally {
                // Ensure local streams flush and close gracefully at the end of loop cycle
                if (fos != null) {
                    fos.flush();
                    fos.close();
                }
            }
        }
    }

    private static List<String> parseArguments(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean hasContent = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (c == '\\' && !inSingleQuotes && !inDoubleQuotes) {
                if (i + 1 < input.length()) {
                    currentToken.append(input.charAt(i + 1));
                    hasContent = true;
                    i++;
                }
            } else if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                hasContent = true;
            } else if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                hasContent = true;
            } else if (inDoubleQuotes && c == '\\') {
                if (i + 1 < input.length()) {
                    char nextChar = input.charAt(i + 1);
                    if (nextChar == '"' || nextChar == '\\' || nextChar == '$' || nextChar == '`') {
                        currentToken.append(nextChar);
                        i++;
                    } else {
                        currentToken.append(c);
                    }
                    hasContent = true;
                } else {
                    currentToken.append(c);
                    hasContent = true;
                }
            } else if (inSingleQuotes || inDoubleQuotes) {
                currentToken.append(c);
            } else if (Character.isWhitespace(c)) {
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