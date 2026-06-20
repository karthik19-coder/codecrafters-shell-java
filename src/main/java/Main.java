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

            // --- ADDED THIS CHECK FOR THE EXIT BUILTIN ---
            if (input.equals("exit")) {
                break;
            }
            // ----------------------------------------------

            // Eval & Print: Treat it as an invalid command for this stage
            System.out.println(input + ": command not found");

            // Loop: The loop automatically continues back to the top!
        }
    }
}