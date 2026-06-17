import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class LoginUI {
    private UserAuth auth = new UserAuth();

    public void show(Stage stage) {
        Label title = new Label("Smart Stopwatch Login");
        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");

        Button loginBtn = new Button("Login");
        Button registerBtn = new Button("Register");
        Label message = new Label();

        loginBtn.setOnAction(e -> {
            String user = usernameField.getText();
            String pass = passwordField.getText();
            if (auth.login(user, pass)) {
                message.setText("Login successful!");
                StopwatchUI stopwatchUI = new StopwatchUI(user);
                stopwatchUI.show(new Stage());
                stage.close();
            } else {
                message.setText("Invalid credentials!");
            }
        });

        registerBtn.setOnAction(e -> {
            String user = usernameField.getText();
            String pass = passwordField.getText();
            if (auth.register(user, pass)) {
                message.setText("Registration successful!");
            } else {
                message.setText("Error registering user!");
            }
        });

        VBox layout = new VBox(10, title, usernameField, passwordField, loginBtn, registerBtn, message);
        layout.setAlignment(Pos.CENTER);
        Scene scene = new Scene(layout, 300, 250);
        stage.setScene(scene);
        stage.setTitle("Login");
        stage.show();
    }
}
