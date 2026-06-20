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

            // --- ADDED THIS CHECK FOR THE ECHO BUILTIN ---
            if (input.startsWith("echo ")) {
                // Extract everything after "echo " (which is 5 characters long)
                System.out.println(input.substring(5));
                continue;
            }
            // -----------------------------------------------

            // Eval & Print: Treat it as an invalid command for this stage
            System.out.println(input + ": command not found");

            // Loop: The loop automatically continues back to the top!
        }
    }
}