import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // Step 1: Keep the prompt from Stage 1
        System.out.print("$ ");

        // Step 2: Read user input
        Scanner scanner = new Scanner(System.in);
        String input = scanner.nextLine().trim();

        // Step 3: For now, treat every command as invalid
        if (!input.isEmpty()) {
            System.out.println(input + ": command not found");
        }
    }
}