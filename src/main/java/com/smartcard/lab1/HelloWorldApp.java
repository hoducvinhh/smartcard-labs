package com.smartcard.hello;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.licel.jcardsim.utils.AIDUtil;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javacard.framework.AID;

import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;
import java.nio.charset.StandardCharsets;

public class HelloWorldApp extends Application {

    private static final String APPLET_AID_HEX = "F000000001";

    private CardSimulator simulator;
    private Label statusLabel;
    private Label statusWordLabel;
    private Label responseDataLabel;
    private Label messageLabel;

    @Override
    public void start(Stage stage) {
        simulator = new CardSimulator();
        statusLabel = new Label();
        statusWordLabel = new Label("-");
        responseDataLabel = new Label("-");
        messageLabel = new Label("-");

        AID appletAID = AIDUtil.create(APPLET_AID_HEX);
        simulator.installApplet(appletAID, HelloWorldApplet.class);
        boolean selected = simulator.selectApplet(appletAID);

        Label title = new Label("Hello World - Java Card Simulator");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        Label aidLabel = new Label("Applet AID: " + APPLET_AID_HEX);
        Label commandLabel = new Label("Command APDU: 00 01 00 00");
        Button sendButton = new Button("Gửi APDU");
        sendButton.setDefaultButton(true);
        sendButton.setDisable(!selected);
        sendButton.setOnAction(event -> sendHelloCommand());

        statusLabel.setText(selected
                ? "Applet đã được chọn, sẵn sàng nhận lệnh."
                : "Không thể chọn Applet với AID: " + APPLET_AID_HEX);

        VBox responseBox = new VBox(8,
                createResultRow("Status Word:", statusWordLabel),
                createResultRow("Response Data (Hex):", responseDataLabel),
                createResultRow("Thông điệp:", messageLabel));
        responseBox.setPadding(new Insets(14));
        responseBox.setStyle("-fx-background-color: #f3f5f7; -fx-background-radius: 8;");

        VBox root = new VBox(16, title, aidLabel, commandLabel, sendButton, statusLabel, responseBox);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-font-family: 'Segoe UI'; -fx-background-color: white;");

        stage.setTitle("Hello World - Java Card");
        stage.setScene(new Scene(root, 520, 300));
        stage.setMinWidth(480);
        stage.show();
    }

    private HBox createResultRow(String title, Label value) {
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-weight: bold;");
        return new HBox(10, titleLabel, value);
    }

    private void sendHelloCommand() {
        CommandAPDU command = new CommandAPDU(0x00, 0x01, 0x00, 0x00);
        ResponseAPDU response = simulator.transmitCommand(command);

        statusLabel.setText("Đã gửi APDU thành công.");
        statusWordLabel.setText(String.format("%04X", response.getSW()));
        responseDataLabel.setText(toHex(response.getData()));
        messageLabel.setText(new String(response.getData(), StandardCharsets.US_ASCII));
    }

    private String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte value : bytes) {
            if (result.length() > 0) {
                result.append(' ');
            }
            result.append(String.format("%02X", value));
        }
        return result.toString();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
