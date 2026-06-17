import javafx.animation.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.effect.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.scene.text.*;
import javafx.stage.*;
import javafx.util.Duration;

public class LoginUI {
    private UserAuth auth = new UserAuth();

    public void show(Stage stage) {
        StackPane root = new StackPane();
        root.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#0a0a1a")),
                new Stop(1, Color.web("#0d1b2e"))),
            CornerRadii.EMPTY, Insets.EMPTY)));

        // --- Decorative animated rings ---
        Pane deco = new Pane();
        deco.setMouseTransparent(true);
        for (int i = 0; i < 4; i++) {
            Circle c = new Circle(40 + i * 35);
            c.setFill(Color.TRANSPARENT);
            c.setStroke(Color.web("#00d4ff", 0.05 + i * 0.02));
            c.setStrokeWidth(1);
            c.setCenterX(270); c.setCenterY(220);
            deco.getChildren().add(c);
            RotateTransition rt = new RotateTransition(Duration.seconds(12 + i * 5), c);
            rt.setByAngle(i % 2 == 0 ? 360 : -360);
            rt.setCycleCount(Animation.INDEFINITE); rt.play();
        }

        // --- Card ---
        VBox card = new VBox(16);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(38, 44, 38, 44));
        card.setMaxWidth(340);
        card.setBackground(new Background(new BackgroundFill(
            Color.web("#0e1a2e", 0.95), new CornerRadii(20), Insets.EMPTY)));
        card.setBorder(new Border(new BorderStroke(
            Color.web("#00d4ff", 0.25), BorderStrokeStyle.SOLID,
            new CornerRadii(20), new BorderWidths(1))));
        card.setEffect(new DropShadow(40, Color.web("#00d4ff", 0.15)));

        // Icon + title
        Text icon = new Text("⏱");
        icon.setFont(Font.font(38));
        Label title = new Label("STOPWATCH");
        title.setFont(Font.font("System", FontWeight.BOLD, 22));
        title.setTextFill(Color.web("#00d4ff"));
        Label sub = new Label("Precision time tracking");
        sub.setFont(Font.font("System", 11));
        sub.setTextFill(Color.web("#4a7a9b"));
        VBox hdr = new VBox(3, icon, title, sub);
        hdr.setAlignment(Pos.CENTER);

        // Divider
        Region div = new Region();
        div.setMinHeight(1); div.setMaxHeight(1);
        div.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0,0,1,0,true,CycleMethod.NO_CYCLE,
                new Stop(0,Color.TRANSPARENT),
                new Stop(0.5,Color.web("#00d4ff",0.4)),
                new Stop(1,Color.TRANSPARENT)),
            CornerRadii.EMPTY, Insets.EMPTY)));

        // Fields
        Label uLbl = new Label("USERNAME"); styleLabel(uLbl);
        TextField uField = new TextField(); styleField(uField, "Enter username");
        Label pLbl = new Label("PASSWORD"); styleLabel(pLbl);
        PasswordField pField = new PasswordField(); stylePassField(pField, "Enter password");

        Label msg = new Label(" ");
        msg.setFont(Font.font("System", 11));
        msg.setTextFill(Color.web("#ef5350"));
        msg.setWrapText(true);

        Button loginBtn = new Button("Sign In");
        styleMainBtn(loginBtn, "#00d4ff", "#0097b3");
        loginBtn.setMaxWidth(Double.MAX_VALUE);

        Button regBtn = new Button("Create Account");
        styleGhostBtn(regBtn);
        regBtn.setMaxWidth(Double.MAX_VALUE);

        loginBtn.setOnAction(e -> {
            String u = uField.getText().trim(), p = pField.getText();
            if (u.isEmpty() || p.isEmpty()) { msg.setText("Please fill in all fields."); msg.setTextFill(Color.web("#ef5350")); return; }
            if (auth.login(u, p)) {
                msg.setText("Welcome back, " + u + "!"); msg.setTextFill(Color.web("#66bb6a"));
                FadeTransition ft = new FadeTransition(Duration.millis(350), card);
                ft.setToValue(0);
                ft.setOnFinished(ev -> { StopwatchUI sw = new StopwatchUI(u); sw.show(new Stage()); stage.close(); });
                ft.play();
            } else { msg.setText("Invalid credentials. Try again."); shake(card); }
        });
        regBtn.setOnAction(e -> {
            String u = uField.getText().trim(), p = pField.getText();
            if (u.isEmpty() || p.isEmpty()) { msg.setText("Please fill in all fields."); return; }
            if (auth.register(u, p)) { msg.setText("Account created! Sign in now."); msg.setTextFill(Color.web("#66bb6a")); }
            else { msg.setText("Username already taken."); msg.setTextFill(Color.web("#ef5350")); }
        });

        card.getChildren().addAll(hdr, div, uLbl, uField, pLbl, pField, loginBtn, regBtn, msg);
        root.getChildren().addAll(deco, card);

        Scene scene = new Scene(root, 420, 480);
        stage.setTitle("Stopwatch — Sign In");
        stage.setScene(scene);
        stage.setResizable(false);
        card.setOpacity(0); card.setTranslateY(20);
        stage.show();
        FadeTransition ft = new FadeTransition(Duration.millis(600), card); ft.setToValue(1);
        TranslateTransition tt = new TranslateTransition(Duration.millis(600), card); tt.setToY(0);
        new ParallelTransition(ft, tt).play();
    }

    private void styleLabel(Label l) {
        l.setFont(Font.font("System", FontWeight.BOLD, 9));
        l.setTextFill(Color.web("#4a7a9b"));
        l.setPadding(new Insets(4,0,0,0));
    }
    private void styleField(TextField tf, String p) {
        tf.setPromptText(p);
        tf.setStyle("-fx-background-color:#0b1624;-fx-text-fill:#d0eaf8;-fx-prompt-text-fill:#2a4a6a;-fx-border-color:#1a3a5a;-fx-border-radius:8;-fx-background-radius:8;-fx-padding:9 12 9 12;-fx-font-size:13px;");
        tf.focusedProperty().addListener((o,v,n)-> tf.setStyle(tf.getStyle().replace(n?"-fx-border-color:#1a3a5a;":"-fx-border-color:#00d4ff;",n?"-fx-border-color:#00d4ff;":"-fx-border-color:#1a3a5a;")));
    }
    private void stylePassField(PasswordField pf, String p) {
        pf.setPromptText(p);
        pf.setStyle("-fx-background-color:#0b1624;-fx-text-fill:#d0eaf8;-fx-prompt-text-fill:#2a4a6a;-fx-border-color:#1a3a5a;-fx-border-radius:8;-fx-background-radius:8;-fx-padding:9 12 9 12;-fx-font-size:13px;");
        pf.focusedProperty().addListener((o,v,n)-> pf.setStyle(pf.getStyle().replace(n?"-fx-border-color:#1a3a5a;":"-fx-border-color:#00d4ff;",n?"-fx-border-color:#00d4ff;":"-fx-border-color:#1a3a5a;")));
    }
    private void styleMainBtn(Button b, String c1, String c2) {
        String s = "-fx-background-color:linear-gradient(to right,"+c1+","+c2+");-fx-text-fill:#0a0a1a;-fx-font-weight:bold;-fx-font-size:13px;-fx-background-radius:9;-fx-padding:10 0 10 0;-fx-cursor:hand;";
        b.setStyle(s);
        b.setOnMouseEntered(e->b.setStyle(s.replace(c1+","+c2,"#33e0ff,#00b8d4")));
        b.setOnMouseExited(e->b.setStyle(s));
    }
    private void styleGhostBtn(Button b) {
        String s = "-fx-background-color:transparent;-fx-text-fill:#4a7a9b;-fx-font-size:12px;-fx-background-radius:9;-fx-border-color:#1a3a5a;-fx-border-radius:9;-fx-padding:8 0 8 0;-fx-cursor:hand;";
        b.setStyle(s);
        b.setOnMouseEntered(e->b.setStyle(s.replace("-fx-border-color:#1a3a5a;","-fx-border-color:#00d4ff;").replace("-fx-text-fill:#4a7a9b;","-fx-text-fill:#00d4ff;")));
        b.setOnMouseExited(e->b.setStyle(s));
    }
    private void shake(Node n) {
        TranslateTransition tt = new TranslateTransition(Duration.millis(60), n);
        tt.setFromX(0); tt.setByX(10); tt.setCycleCount(6); tt.setAutoReverse(true); tt.play();
    }
}
