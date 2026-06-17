import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class StopwatchUI {
    private Stopwatch stopwatch = new Stopwatch();
    private TimeLapse timeLapse = new TimeLapse();
    private Label timeLabel = new Label("00:00:00.000");
    private TextArea lapsArea = new TextArea();
    private Thread timerThread;
    private boolean running = false;
    private String username;

    public StopwatchUI(String username) {
        this.username = username;
    }

    public void show(Stage stage) {
        timeLabel.setStyle("-fx-font-size: 48px; -fx-font-weight: bold; -fx-font-family: 'Consolas';");
        lapsArea.setEditable(false);

        Button startBtn = new Button("Start");
        Button lapBtn = new Button("Lap");
        Button stopBtn = new Button("Stop");
        Button resetBtn = new Button("Reset");
        Button logoutBtn = new Button("Logout");

        startBtn.setOnAction(e -> startStopwatch());
        lapBtn.setOnAction(e -> recordLap());
        stopBtn.setOnAction(e -> stopStopwatch());
        resetBtn.setOnAction(e -> resetStopwatch());
        logoutBtn.setOnAction(e -> {
            stopTimerThread();
            stage.close();
            LoginUI loginUI = new LoginUI();
            loginUI.show(new Stage());
        });

        VBox layout = new VBox(15, new Label("Welcome, " + username), timeLabel,
                startBtn, lapBtn, stopBtn, resetBtn, lapsArea, logoutBtn);
        layout.setAlignment(Pos.CENTER);
        Scene scene = new Scene(layout, 500, 500);

        // Keyboard shortcuts
        scene.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case SPACE:
                    if (!running) startStopwatch();
                    else stopStopwatch();
                    break;
                case ENTER:
                    recordLap();
                    break;
                case ESCAPE:
                    stage.close();
                    LoginUI loginUI = new LoginUI();
                    loginUI.show(new Stage());
                    break;
                case R: // quick reset shortcut
                    resetStopwatch();
                    break;
                default:
                    break;
            }
        });

        stage.setScene(scene);
        stage.setTitle("Stopwatch");
        stage.show();
    }

    private void startStopwatch() {
        stopwatch.start();
        running = true;
        startTimerThread();
    }

    private void stopStopwatch() {
        stopwatch.stop();
        running = false;
        stopTimerThread();
        timeLabel.setText(" " + formatClock(stopwatch.getElapsedTime()));
    }

    private void resetStopwatch() {
        stopTimerThread();
        stopwatch.reset();   
        running = false;
        timeLabel.setText("00:00:00.000");
        lapsArea.clear();
        timeLapse = new TimeLapse();
    }

    private void recordLap() {
        long lapTime = stopwatch.getElapsedTime();
        timeLapse.addLap(lapTime);
        lapsArea.appendText("Lap " + timeLapse.getLaps().size() + ": " + formatClock(lapTime) + "\n");
    }

    private void startTimerThread() {
        stopTimerThread();
        timerThread = new Thread(() -> {
            while (running) {
                Platform.runLater(() -> timeLabel.setText(formatClock(stopwatch.getElapsedTime())));
                try {
                    Thread.sleep(50); 
                } catch (InterruptedException ex) {
                    break;
                }
            }
        });
        timerThread.setDaemon(true);
        timerThread.start();
    }

    private void stopTimerThread() {
        if (timerThread != null && timerThread.isAlive()) {
            timerThread.interrupt();
        }
    }

    private String formatClock(long millis) {
        long seconds = millis / 1000;
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        long ms = millis % 1000;
        return String.format("%02d:%02d:%02d.%03d", hours, minutes, secs, ms);
    }
}
