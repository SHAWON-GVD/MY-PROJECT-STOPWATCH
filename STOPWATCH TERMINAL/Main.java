import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        UserAuth auth = new UserAuth();
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Terminal Stopwatch ===");

        boolean loggedIn = false;
        String username = "";

        while (!loggedIn) {
            System.out.print("Do you want to (login/register)? ");
            String choice = scanner.nextLine().trim().toLowerCase();

            System.out.print("Username: ");
            username = scanner.nextLine().trim();
            System.out.print("Password: ");
            String password = scanner.nextLine().trim();

            if (choice.equals("login")) {
                if (auth.login(username, password)) {
                    System.out.println("Login successful! Welcome, " + username);
                    loggedIn = true;
                } else {
                    System.out.println("Login failed. Try again.");
                }
            } else if (choice.equals("register")) {
                if (auth.register(username, password)) {
                    System.out.println("Registration successful! You can now log in.");
                } else {
                    System.out.println("Error registering user.");
                }
            } else {
                System.out.println("Invalid choice. Type 'login' or 'register'.");
            }
        }

        // Once logged in, run the stopwatch
        Stopwatch stopwatch = new Stopwatch();
        TimeLapse timeLapse = new TimeLapse();

        System.out.println("\n=== Stopwatch Controls ===");
        System.out.println("Commands: start | stop | lap | reset | exit");

        boolean running = true;
        while (running) {
            System.out.print("> ");
            String command = scanner.nextLine().trim().toLowerCase();

            switch (command) {
                case "start":
                    stopwatch.start();
                    System.out.println("Stopwatch started...");
                    break;

                case "stop":
                    stopwatch.stop();
                    System.out.println("Stopped at: " + formatClock(stopwatch.getElapsedTime()));
                    break;

                case "lap":
                    long lapTime = stopwatch.getElapsedTime();
                    timeLapse.addLap(lapTime);
                    System.out.println("Lap " + timeLapse.getLaps().size() + ": " + formatClock(lapTime));
                    break;

                case "reset":
                    stopwatch.reset();
                    timeLapse = new TimeLapse();
                    System.out.println("Stopwatch reset.");
                    break;

                case "exit":
                    running = false;
                    System.out.println("Goodbye, " + username + "!");
                    break;

                default:
                    System.out.println("Unknown command. Try: start | stop | lap | reset | exit");
            }
        }

        scanner.close();
    }

    // Format elapsed time as HH:MM:SS.ms
    private static String formatClock(long millis) {
        long seconds = millis / 1000;
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        long ms = millis % 1000;
        return String.format("%02d:%02d:%02d.%03d", hours, minutes, secs, ms);
    }
}
