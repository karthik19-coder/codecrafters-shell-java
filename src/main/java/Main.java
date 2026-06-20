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

            // Handle the type builtin
            if (input.startsWith("type ")) {
                String arg = input.substring(5).trim();

                if (arg.equals("echo") || arg.equals("exit") || arg.equals("type")) {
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

            // --- ADDED: Handle external command execution ---
            // Split the input by spaces to separate the command from its arguments
            String[] parts = input.split(" +");
            String command = parts[0];

            String executablePath = findInPath(command);
            if (executablePath != null) {
                // Prepare the full list of arguments for ProcessBuilder
                List<String> commandList = new ArrayList<>();
                commandList.add(executablePath); // Use full resolved path
                for (int i = 1; i < parts.length; i++) {
                    commandList.add(parts[i]);
                }

                // Initialize ProcessBuilder, inherit IO to output directly to terminal
                ProcessBuilder pb = new ProcessBuilder(commandList);
                pb.inheritIO();
                Process process = pb.start();
                process.waitFor(); // Wait for the program to complete before prompting again
            } else {
                System.out.println(input + ": command not found");
            }
            // -------------------------------------------------
        }
    }

    // Helper method to look up a command in the system PATH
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