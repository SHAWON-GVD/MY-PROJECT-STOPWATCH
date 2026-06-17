import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.canvas.*;
import javafx.scene.control.*;
import javafx.scene.effect.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.scene.text.*;
import javafx.stage.*;
import javafx.util.Duration;
import java.util.*;

public class StopwatchUI {
    private Stopwatch stopwatch = new Stopwatch();
    private TimeLapse timeLapse = new TimeLapse();
    private boolean running = false;
    private Thread timerThread;
    private String username;

    // Watch face canvas
    private Canvas watchCanvas;
    private static final double CX = 200, CY = 200, R = 165;

    // Particle system for edge motion
    private List<Particle> particles = new ArrayList<>();
    private AnimationTimer particleTimer;
    private double sweepAngle = 0; // degrees, for the arc progress indicator

    // Time display
    private Label hoursLabel, minutesLabel, secondsLabel, msLabel;

    public StopwatchUI(String username) { this.username = username; }

    // ─── Particle inner class ─────────────────────────────────────
    private static class Particle {
        double angle;     // position on circle circumference (radians)
        double speed;     // radians per frame
        double size;
        double alpha;
        double alphaSpeed;
        double trailLength; // radians
        Color color;
        boolean active;

        Particle(boolean running) { reset(running); }

        void reset(boolean isRunning) {
            angle = Math.random() * 2 * Math.PI;
            speed = (0.01 + Math.random() * 0.025) * (isRunning ? 1 : 0.3);
            size  = 2.5 + Math.random() * 3.5;
            alpha = 0.5 + Math.random() * 0.5;
            alphaSpeed = 0.005 + Math.random() * 0.01;
            trailLength = 0.08 + Math.random() * 0.18;
            double[] colors = {0x00d4ff, 0x00ffcc, 0x4488ff, 0x88ddff, 0xffffff};
            int col = (int)(Math.random() * colors.length);
            color = Color.web(String.format("#%06x", (int)colors[col]));
            active = true;
        }

        void update(boolean isRunning) {
            double spd = isRunning ? speed : speed * 0.2;
            angle += spd;
            if (angle > 2 * Math.PI) angle -= 2 * Math.PI;
            alpha -= alphaSpeed * (isRunning ? 1 : 0.3);
            if (alpha <= 0) { alpha = 0.5 + Math.random() * 0.5; alphaSpeed = 0.005 + Math.random() * 0.01; }
        }

        void draw(GraphicsContext gc, double cx, double cy, double r) {
            // Trail
            for (int t = 10; t >= 0; t--) {
                double ta = angle - trailLength * (t / 10.0);
                double tx = cx + r * Math.cos(ta);
                double ty = cy + r * Math.sin(ta);
                double ta_alpha = alpha * (t / 10.0) * 0.5;
                gc.setFill(Color.color(color.getRed(), color.getGreen(), color.getBlue(), ta_alpha));
                double ts = size * (t / 10.0) * 0.7;
                gc.fillOval(tx - ts/2, ty - ts/2, ts, ts);
            }
            // Head
            double px = cx + r * Math.cos(angle);
            double py = cy + r * Math.sin(angle);
            gc.setFill(Color.color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
            gc.fillOval(px - size/2, py - size/2, size, size);
            // Glow
            RadialGradient glow = new RadialGradient(0,0,0.5,0.5,0.5,true,CycleMethod.NO_CYCLE,
                new Stop(0, Color.color(color.getRed(),color.getGreen(),color.getBlue(), alpha*0.6)),
                new Stop(1, Color.TRANSPARENT));
            gc.setFill(glow);
            gc.fillOval(px - size*2, py - size*2, size*4, size*4);
        }
    }

    public void show(Stage stage) {
        // ── Root ───────────────────────────────────────────────────
        BorderPane root = new BorderPane();
        root.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0,0,1,1,true,CycleMethod.NO_CYCLE,
                new Stop(0,Color.web("#070c16")),
                new Stop(1,Color.web("#0b1828"))),
            CornerRadii.EMPTY, Insets.EMPTY)));

        // ── Top bar ────────────────────────────────────────────────
        HBox topBar = new HBox();
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(14, 20, 14, 20));
        topBar.setBackground(new Background(new BackgroundFill(
            Color.web("#0a1520", 0.8), CornerRadii.EMPTY, Insets.EMPTY)));
        topBar.setBorder(new Border(new BorderStroke(Color.web("#1a3a5a"),
            BorderStrokeStyle.SOLID, CornerRadii.EMPTY, new BorderWidths(0,0,1,0))));

        Text icon = new Text("⏱"); icon.setFont(Font.font(20));
        Label appName = new Label("  STOPWATCH");
        appName.setFont(Font.font("System", FontWeight.BOLD, 16));
        appName.setTextFill(Color.web("#00d4ff"));
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        Label userLbl = new Label("● " + username);
        userLbl.setFont(Font.font("System", 11));
        userLbl.setTextFill(Color.web("#4a8aaa"));
        Button logoutBtn = new Button("Logout");
        String lbs = "-fx-background-color:transparent;-fx-text-fill:#4a7a9b;-fx-border-color:#1a3a5a;-fx-border-radius:6;-fx-background-radius:6;-fx-padding:4 10 4 10;-fx-font-size:11px;-fx-cursor:hand;";
        logoutBtn.setStyle(lbs);
        logoutBtn.setOnMouseEntered(e->logoutBtn.setStyle(lbs.replace("#1a3a5a","#00d4ff").replace("#4a7a9b","#00d4ff")));
        logoutBtn.setOnMouseExited(e->logoutBtn.setStyle(lbs));
        topBar.getChildren().addAll(icon, appName, sp, userLbl, new Label("  "), logoutBtn);

        // ── Watch face canvas ──────────────────────────────────────
        watchCanvas = new Canvas(400, 400);
        StackPane watchPane = new StackPane(watchCanvas);
        watchPane.setPadding(new Insets(10, 20, 0, 20));

        // ── Time label overlay (inside circle) ────────────────────
        VBox timeOverlay = new VBox(0);
        timeOverlay.setAlignment(Pos.CENTER);
        timeOverlay.setMouseTransparent(true);

        hoursLabel = new Label("00");
        minutesLabel = new Label("00");
        secondsLabel = new Label("00");
        msLabel = new Label(".000");

        hoursLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        hoursLabel.setTextFill(Color.web("#4a8aaa"));
        minutesLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        minutesLabel.setTextFill(Color.web("#4a8aaa"));

        HBox mainTime = new HBox(0);
        mainTime.setAlignment(Pos.CENTER);
        Label colonA = new Label(":"); colonA.setFont(Font.font("System",FontWeight.BOLD,38)); colonA.setTextFill(Color.web("#1a5a7a"));
        Label colonB = new Label(":"); colonB.setFont(Font.font("System",FontWeight.BOLD,38)); colonB.setTextFill(Color.web("#1a5a7a"));
        secondsLabel.setFont(Font.font("System", FontWeight.BOLD, 44));
        secondsLabel.setTextFill(Color.web("#00d4ff"));
        msLabel.setFont(Font.font("System", FontWeight.BOLD, 18));
        msLabel.setTextFill(Color.web("#007a99"));
        msLabel.setPadding(new Insets(14,0,0,4));
        Label hrLbl = new Label("00"); hrLbl.setFont(Font.font("System",FontWeight.BOLD,38)); hrLbl.setTextFill(Color.web("#2a7aaa"));
        Label mnLbl = new Label("00"); mnLbl.setFont(Font.font("System",FontWeight.BOLD,38)); mnLbl.setTextFill(Color.web("#1a90c0"));
        hoursLabel = hrLbl; minutesLabel = mnLbl;
        mainTime.getChildren().addAll(hrLbl, colonA, mnLbl, colonB, secondsLabel, msLabel);

        Label statusLbl = new Label("READY");
        statusLbl.setFont(Font.font("System", FontWeight.BOLD, 10));
        statusLbl.setTextFill(Color.web("#2a5a7a"));
        statusLbl.setPadding(new Insets(6,0,0,0));

        timeOverlay.getChildren().addAll(mainTime, statusLbl);
        StackPane.setAlignment(timeOverlay, Pos.CENTER);
        watchPane.getChildren().add(timeOverlay);

        // Store status label ref
        final Label statusRef = statusLbl;

        // ── Lap list ───────────────────────────────────────────────
        VBox lapSection = new VBox(6);
        lapSection.setPadding(new Insets(0, 20, 10, 20));
        Label lapHeader = new Label("LAP TIMES");
        lapHeader.setFont(Font.font("System", FontWeight.BOLD, 10));
        lapHeader.setTextFill(Color.web("#2a5a7a"));
        ScrollPane lapScroll = new ScrollPane();
        lapScroll.setStyle("-fx-background:transparent;-fx-background-color:transparent;-fx-border-color:#1a3a5a;-fx-border-radius:8;");
        lapScroll.setPrefHeight(90);
        lapScroll.setFitToWidth(true);
        VBox lapList = new VBox(3);
        lapList.setPadding(new Insets(6,10,6,10));
        lapScroll.setContent(lapList);
        lapSection.getChildren().addAll(lapHeader, lapScroll);

        // ── Buttons ────────────────────────────────────────────────
        HBox btnRow = new HBox(12);
        btnRow.setAlignment(Pos.CENTER);
        btnRow.setPadding(new Insets(10, 20, 20, 20));

        Button startBtn  = makeBtn("▶  Start",  "#00d4ff", "#0097b3");
        Button lapBtn    = makeBtn("⊙  Lap",    "#00ccaa", "#009988");
        Button stopBtn   = makeBtn("■  Stop",   "#ff6b6b", "#cc4444");
        Button resetBtn  = makeBtn("↺  Reset",  "#7a8aaa", "#556677");

        btnRow.getChildren().addAll(startBtn, lapBtn, stopBtn, resetBtn);

        // ── Assemble ───────────────────────────────────────────────
        VBox centerBox = new VBox(0, watchPane, lapSection, btnRow);
        root.setTop(topBar);
        root.setCenter(centerBox);

        // ── Init particles ─────────────────────────────────────────
        for (int i = 0; i < 28; i++) particles.add(new Particle(false));

        // ── Animation loop ─────────────────────────────────────────
        particleTimer = new AnimationTimer() {
            @Override public void handle(long now) {
                drawWatch();
                for (Particle p : particles) p.update(running);
            }
        };
        particleTimer.start();

        // ── Button actions ─────────────────────────────────────────
        startBtn.setOnAction(e -> {
            if (!running) {
                stopwatch.start(); running = true;
                statusRef.setText("RUNNING"); statusRef.setTextFill(Color.web("#00d4ff"));
                startTimerThread();
            }
        });
        stopBtn.setOnAction(e -> {
            if (running) {
                stopwatch.stop(); running = false;
                stopTimerThread();
                statusRef.setText("PAUSED"); statusRef.setTextFill(Color.web("#ffaa44"));
                updateDisplay(stopwatch.getElapsedTime());
            }
        });
        lapBtn.setOnAction(e -> {
            if (running) {
                long t = stopwatch.getElapsedTime();
                timeLapse.addLap(t);
                int n = timeLapse.getLaps().size();
                HBox row = new HBox(8);
                Label num = new Label("Lap " + n); num.setFont(Font.font("System",FontWeight.BOLD,11)); num.setTextFill(Color.web("#00d4ff")); num.setMinWidth(45);
                Label val = new Label(formatClock(t)); val.setFont(Font.font("System",11)); val.setTextFill(Color.web("#a0c8e0"));
                row.getChildren().addAll(num, val);
                lapList.getChildren().add(0, row);
            }
        });
        resetBtn.setOnAction(e -> {
            stopTimerThread(); stopwatch.reset(); running = false;
            timeLapse = new TimeLapse(); sweepAngle = 0;
            lapList.getChildren().clear();
            hoursLabel.setText("00"); minutesLabel.setText("00");
            secondsLabel.setText("00"); msLabel.setText(".000");
            statusRef.setText("READY"); statusRef.setTextFill(Color.web("#2a5a7a"));
        });

        logoutBtn.setOnAction(e -> {
            stopTimerThread(); particleTimer.stop();
            stage.close(); new LoginUI().show(new Stage());
        });

        // Keyboard shortcuts
        Scene scene = new Scene(root, 440, 700);
        scene.setOnKeyPressed(ev -> {
            switch(ev.getCode()) {
                case SPACE: if (!running) startBtn.fire(); else stopBtn.fire(); break;
                case ENTER: lapBtn.fire(); break;
                case R: resetBtn.fire(); break;
                case ESCAPE: logoutBtn.fire(); break;
                default: break;
            }
        });

        stage.setTitle("Stopwatch");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();

        // Entrance
        root.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(600), root);
        ft.setToValue(1); ft.play();
    }

    // ── Draw watch face ─────────────────────────────────────────────
    private void drawWatch() {
        GraphicsContext gc = watchCanvas.getGraphicsContext2D();
        double w = watchCanvas.getWidth(), h = watchCanvas.getHeight();
        gc.clearRect(0, 0, w, h);

        // -- Outer glow ring --
        for (int i = 5; i >= 1; i--) {
            gc.setStroke(Color.web("#00d4ff", 0.03 * i));
            gc.setLineWidth(i * 3.5);
            gc.strokeOval(CX - R - i*3, CY - R - i*3, (R + i*3)*2, (R + i*3)*2);
        }

        // -- Background circle --
        RadialGradient bg = new RadialGradient(0,0,0.45,0.4,0.7,true,CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#0d2035")),
            new Stop(0.7, Color.web("#081525")),
            new Stop(1, Color.web("#060e1a")));
        gc.setFill(bg);
        gc.fillOval(CX-R, CY-R, R*2, R*2);

        // -- Tick marks --
        for (int i = 0; i < 60; i++) {
            double a = Math.toRadians(i * 6 - 90);
            boolean major = i % 5 == 0;
            double r1 = R - (major ? 14 : 7);
            double r2 = R - 2;
            double x1 = CX + r1 * Math.cos(a), y1 = CY + r1 * Math.sin(a);
            double x2 = CX + r2 * Math.cos(a), y2 = CY + r2 * Math.sin(a);
            gc.setStroke(major ? Color.web("#00d4ff", 0.6) : Color.web("#1a4a6a", 0.5));
            gc.setLineWidth(major ? 2 : 1);
            gc.strokeLine(x1, y1, x2, y2);
            if (major) {
                int num = i / 5 == 0 ? 60 : i / 5 * 5;
                gc.setFill(Color.web("#1a6a8a", 0.7));
                gc.setFont(javafx.scene.text.Font.font("System", 9));
                gc.fillText(String.valueOf(num), CX + (R-26)*Math.cos(a)-5, CY + (R-26)*Math.sin(a)+4);
            }
        }

        // -- Progress arc (based on elapsed seconds mod 60) --
        long elapsed = stopwatch.getElapsedTime();
        double secFrac = (elapsed / 1000.0) % 60.0;
        sweepAngle = secFrac / 60.0 * 360.0;

        // Background arc track
        gc.setStroke(Color.web("#0a2a40", 0.7));
        gc.setLineWidth(6);
        gc.strokeOval(CX - R + 8, CY - R + 8, (R-8)*2, (R-8)*2);

        // Colored progress arc
        if (sweepAngle > 0) {
            gc.setStroke(new LinearGradient(CX-R,CY, CX+R,CY, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#00d4ff")), new Stop(1, Color.web("#00ffcc"))));
            gc.setLineWidth(5);
            gc.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
            double startRad = Math.toRadians(-90);
            double sweepRad = Math.toRadians(sweepAngle);
            gc.strokeArc(CX-R+8, CY-R+8, (R-8)*2, (R-8)*2,
                90, -sweepAngle, javafx.scene.shape.ArcType.OPEN);
        }

        // -- Second hand --
        if (elapsed > 0 || running) {
            double secAngle = Math.toRadians(secFrac / 60.0 * 360.0 - 90);
            gc.setStroke(Color.web("#00ffcc", 0.9));
            gc.setLineWidth(2);
            gc.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
            gc.strokeLine(CX, CY, CX + (R-20)*Math.cos(secAngle), CY + (R-20)*Math.sin(secAngle));
            // Counter weight
            gc.strokeLine(CX, CY, CX - 18*Math.cos(secAngle), CY - 18*Math.sin(secAngle));
        }

        // -- Center dot --
        gc.setFill(Color.web("#00d4ff"));
        gc.fillOval(CX-5, CY-5, 10, 10);
        gc.setFill(Color.web("#0a1828"));
        gc.fillOval(CX-3, CY-3, 6, 6);

        // -- Particles (edge motion) --
        for (Particle p : particles) p.draw(gc, CX, CY, R + 2);

        // -- Border ring --
        gc.setStroke(Color.web("#00d4ff", running ? 0.35 : 0.15));
        gc.setLineWidth(2);
        gc.strokeOval(CX-R, CY-R, R*2, R*2);
    }

    // ── Timer thread ────────────────────────────────────────────────
    private void startTimerThread() {
        stopTimerThread();
        timerThread = new Thread(() -> {
            while (running) {
                long t = stopwatch.getElapsedTime();
                Platform.runLater(() -> updateDisplay(t));
                try { Thread.sleep(33); } catch (InterruptedException ex) { break; }
            }
        });
        timerThread.setDaemon(true);
        timerThread.start();
    }
    private void stopTimerThread() {
        if (timerThread != null && timerThread.isAlive()) timerThread.interrupt();
    }
    private void updateDisplay(long millis) {
        long s = millis/1000, h = s/3600, m = (s%3600)/60, sec = s%60, ms = millis%1000;
        hoursLabel.setText(String.format("%02d", h));
        minutesLabel.setText(String.format("%02d", m));
        secondsLabel.setText(String.format("%02d", sec));
        msLabel.setText(String.format(".%03d", ms));
    }
    private String formatClock(long millis) {
        long s=millis/1000, h=s/3600, m=(s%3600)/60, sec=s%60, ms=millis%1000;
        return String.format("%02d:%02d:%02d.%03d", h, m, sec, ms);
    }

    // ── Button factory ───────────────────────────────────────────────
    private Button makeBtn(String text, String c1, String c2) {
        Button b = new Button(text);
        String s = "-fx-background-color:linear-gradient(to bottom,"+c1+","+c2+");-fx-text-fill:#050d18;-fx-font-weight:bold;-fx-font-size:12px;-fx-background-radius:22;-fx-padding:9 18 9 18;-fx-cursor:hand;-fx-effect:dropshadow(gaussian,"+c1+"88,8,0,0,2);";
        b.setStyle(s);
        b.setOnMouseEntered(e->b.setStyle(s+"-fx-opacity:0.85;"));
        b.setOnMouseExited(e->b.setStyle(s));
        return b;
    }
}
