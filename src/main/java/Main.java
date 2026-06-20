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

            // Handle the exit builtin
            if (input.equals("exit")) {
                break;
            }

            // Handle the echo builtin
            if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
                continue;
            }

            // Handle the pwd builtin
            if (input.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
                continue;
            }

            // Handle the cd builtin with support for relative, absolute, and home paths
            if (input.startsWith("cd ")) {
                String targetDir = input.substring(3).trim();
                Path path;

                // --- UPDATED: Handle the home directory shortcut (~) ---
                if (targetDir.equals("~")) {
                    String homeDir = System.getenv("HOME");
                    if (homeDir == null) {
                        // Fallback mechanism just in case
                        homeDir = System.getProperty("user.home");
                    }
                    path = Paths.get(homeDir);
                } else {
                    path = Paths.get(targetDir);
                    // Resolve relative paths safely against our tracked user.dir
                    if (!path.isAbsolute()) {
                        path = Paths.get(System.getProperty("user.dir")).resolve(path).normalize();
                    } else {
                        path = path.normalize();
                    }
                }
                // -------------------------------------------------------

                if (Files.exists(path) && Files.isDirectory(path)) {
                    System.setProperty("user.dir", path.toAbsolutePath().toString());
                } else {
                    System.out.println("cd: " + targetDir + ": No such file or directory");
                }
                continue;
            }

            // Handle the type builtin
            if (input.startsWith("type ")) {
                String arg = input.substring(5).trim();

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
            String[] parts = input.split(" +");
            String command = parts[0];

            String executablePath = findInPath(command);
            if (executablePath != null) {
                List<String> commandList = new ArrayList<>();
                commandList.add(command);
                for (int i = 1; i < parts.length; i++) {
                    commandList.add(parts[i]);
                }

                ProcessBuilder pb = new ProcessBuilder(commandList);
                pb.directory(new File(System.getProperty("user.dir")));
                pb.inheritIO();
                Process process = pb.start();
                process.waitFor();
            } else {
                System.out.println(input + ": command not found");
            }
        }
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