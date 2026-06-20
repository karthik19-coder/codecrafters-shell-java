import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        // Start the infinite REPL loop
        while (true) {
            // Read: Display the prompt
            System.out.print("$ ");

            // Check if there is an input stream available (avoids crashes on EOF)
            if (!scanner.hasNextLine()) {
                break;
            }

            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            // Check if the user wants to exit
            if (input.equals("exit")) {
                break;
            }

            // Check for the echo builtin
            if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
                continue;
            }

            // Updated check for the type builtin
            if (input.startsWith("type ")) {
                String arg = input.substring(5).trim();

                // 1. Check if the argument is a known builtin command
                if (arg.equals("echo") || arg.equals("exit") || arg.equals("type")) {
                    System.out.println(arg + " is a shell builtin");
                    continue;
                }

                // 2. Search for the command in the PATH directories
                String pathEnv = System.getenv("PATH");
                boolean found = false;

                if (pathEnv != null) {
                    // Split the path using the OS-specific path separator (':' on Linux/macOS, ';'
                    // on Windows)
                    String[] directories = pathEnv.split(File.pathSeparator);

                    for (String dir : directories) {
                        Path filePath = Paths.get(dir, arg);
                        // Check if the file exists and is executable
                        if (Files.exists(filePath) && Files.isExecutable(filePath)) {
                            System.out.println(arg + " is " + filePath.toAbsolutePath());
                            found = true;
                            break; // Stop searching once the first executable match is found
                        }
                    }
                }

                // 3. If not found anywhere, print not found
                if (!found) {
                    System.out.println(arg + ": not found");
                }
                continue;
            }

            // Eval & Print: Treat it as an invalid command for this stage
            System.out.println(input + ": command not found");

            // Loop: The loop automatically continues back to the top!
        }
    }
}