package com.smartcard.lab6.app;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.lab6.bai1.ShaDigestApplet;
import com.smartcard.lab6.bai2.InitializedShaApplet;
import com.smartcard.lab6.bai3.RsaSignatureApplet;
import com.smartcard.lab6.bai4.AesCipherApplet;
import com.smartcard.lab6.bai5.RandomDataApplet;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import javax.smartcardio.ResponseAPDU;
import java.nio.charset.StandardCharsets;

/**
 * ỨNG DỤNG GIAO DIỆN JAVAFX: BÀI THỰC HÀNH SỐ 6 – MẬT MÃ TRONG JAVA CARD
 * 4 Tab tương ứng 4 mục mật mã cốt lõi:
 * - Tab 1 (6.1): Hàm băm SHA-1 (MessageDigest & InitializedMessageDigest)
 * - Tab 2 (6.2): Ký số & Xác minh chữ ký RSA-1024
 * - Tab 3 (6.3): Mã hóa & Giải mã AES-128 ECB
 * - Tab 4 (6.4): Tạo dữ liệu ngẫu nhiên (RandomData)
 */
public class Lab6SmartCardApp extends Application {

    private CardSimulator simulator;

    // Tab 1 (SHA)
    private TextField txtHashInput;
    private TextArea txtHashResult;

    // Tab 2 (RSA)
    private TextArea txtRsaSignature;
    private Label lblRsaVerifyResult;

    // Tab 3 (AES)
    private TextField txtAesInput;
    private Label lblAesCipherHex;
    private Label lblAesPlainHex;

    // Tab 4 (Random)
    private TextArea txtRandomLog;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, ShaDigestApplet.AID_HEX, ShaDigestApplet.class);
        CardTerminalHelper.installApplet(simulator, InitializedShaApplet.AID_HEX, InitializedShaApplet.class);
        CardTerminalHelper.installApplet(simulator, RsaSignatureApplet.AID_HEX, RsaSignatureApplet.class);
        CardTerminalHelper.installApplet(simulator, AesCipherApplet.AID_HEX, AesCipherApplet.class);
        CardTerminalHelper.installApplet(simulator, RandomDataApplet.AID_HEX, RandomDataApplet.class);

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.getTabs().addAll(
                new Tab("6.1 Hàm băm (SHA-1)", createTab1Hash()),
                new Tab("6.2 Chữ ký số (RSA)", createTab2Rsa()),
                new Tab("6.3 Mã hóa (AES-128)", createTab3Aes()),
                new Tab("6.4 Ngẫu nhiên (RNG)", createTab4Random())
        );

        Label headerTitle = new Label("BÀI THỰC HÀNH SỐ 6 – MẬT MÃ TRONG JAVA CARD");
        headerTitle.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label headerSub = new Label("MessageDigest (SHA-1) • Signature (RSA-1024) • Cipher (AES-128) • RandomData");
        headerSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");

        VBox headerBox = new VBox(4, headerTitle, headerSub);
        headerBox.setPadding(new Insets(16, 20, 12, 20));
        headerBox.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0;");

        BorderPane root = new BorderPane();
        root.setTop(headerBox);
        root.setCenter(tabPane);

        stage.setTitle("Java Card Lab 6 - Cryptography");
        stage.setScene(new Scene(root, 960, 660));
        stage.show();
    }

    private Node createTab1Hash() {
        txtHashInput = new TextField("Hello JavaCard");
        txtHashInput.setPrefWidth(280);

        Button btnHashSample1 = createButton("▶ Applet1: Băm m1,m2,m3 (01..07)", "#2563eb");
        btnHashSample1.setOnAction(e -> runShaHash(ShaDigestApplet.AID_HEX, false, "Applet1 (MessageDigest)"));

        Button btnHashSample2 = createButton("▶ Applet2: InitializedMessageDigest", "#0d9488");
        btnHashSample2.setOnAction(e -> runShaHash(InitializedShaApplet.AID_HEX, false, "Applet2 (InitializedMessageDigest)"));

        Button btnHashCustom = createButton("🔒 Băm chuỗi nhập ở trên", "#7c3aed");
        btnHashCustom.setOnAction(e -> runShaHash(ShaDigestApplet.AID_HEX, true, "Chuỗi tùy chỉnh"));

        HBox row1 = new HBox(10, new Label("Chuỗi tùy chỉnh:"), txtHashInput, btnHashCustom);
        row1.setAlignment(Pos.CENTER_LEFT);
        HBox row2 = new HBox(10, btnHashSample1, btnHashSample2);

        txtHashResult = createLogArea(14);
        VBox box = new VBox(12, row1, row2, new Label("Kết quả giá trị băm SHA-1 (20 byte):"), txtHashResult);
        box.setPadding(new Insets(18));
        return box;
    }

    private Node createTab2Rsa() {
        Button btnSign = createButton("✍ Ký số (INS 0x00 - Private Key)", "#2563eb");
        btnSign.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, RsaSignatureApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, RsaSignatureApplet.INS_SIGN, (byte) 0x01, (byte) 0x02);
            txtRsaSignature.setText(String.format("Chữ ký RSA-1024 (%d byte | SW: %s):\n%s",
                    resp.getData().length, CardTerminalHelper.toHexWord(resp.getSW()), CardTerminalHelper.toHex(resp.getData())));
            lblRsaVerifyResult.setText("Trạng thái xác minh: Đã tạo chữ ký mới, sẵn sàng kiểm tra.");
        });

        Button btnVerify = createButton("✅ Kiểm tra chữ ký (INS 0x01 - Public Key)", "#16a34a");
        btnVerify.setOnAction(e -> runRsaVerify(RsaSignatureApplet.INS_VERIFY));

        Button btnTamper = createButton("⚠ Thử giả mạo dữ liệu khi Verify (INS 0x02)", "#dc2626");
        btnTamper.setOnAction(e -> runRsaVerify(RsaSignatureApplet.INS_TAMPER_VERIFY));

        lblRsaVerifyResult = createBadge("Trạng thái xác minh: (Chưa kiểm tra)", "#1e40af", "#dbeafe");
        txtRsaSignature = createLogArea(12);
        txtRsaSignature.setWrapText(true);

        VBox box = new VBox(12, new HBox(10, btnSign, btnVerify, btnTamper), lblRsaVerifyResult,
                new Label("Chữ ký số RSA 128 byte:"), txtRsaSignature);
        box.setPadding(new Insets(18));
        return box;
    }

    private Node createTab3Aes() {
        txtAesInput = new TextField("1234567890ABCDEF");
        txtAesInput.setPrefWidth(220);

        Button btnEncSample = createButton("🔐 Mã hóa mẫu (01..10)", "#2563eb");
        btnEncSample.setOnAction(e -> runAesEncrypt(null));

        Button btnEncCustom = createButton("🔐 Mã hóa 16 byte ASCII trên", "#7c3aed");
        btnEncCustom.setOnAction(e -> {
            String s = (txtAesInput.getText() + "                ").substring(0, 16);
            runAesEncrypt(s.getBytes(StandardCharsets.US_ASCII));
        });

        Button btnDecrypt = createButton("🔓 Giải mã bản mã hiện tại (INS 0x01)", "#16a34a");
        btnDecrypt.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, AesCipherApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, AesCipherApplet.INS_DECRYPT, (byte) 0x01, (byte) 0x02);
            lblAesPlainHex.setText("Bản rõ giải mã (Hex): " + CardTerminalHelper.toHex(resp.getData())
                    + "  |  ASCII: \"" + CardTerminalHelper.getResponseString(resp) + "\"  (SW: "
                    + CardTerminalHelper.toHexWord(resp.getSW()) + ")");
        });

        lblAesCipherHex = createBadge("Bản mã AES-128 (Hex): (Chưa mã hóa)", "#991b1b", "#fee2e2");
        lblAesPlainHex = createBadge("Bản rõ giải mã (Hex): (Chưa giải mã)", "#166534", "#dcfce7");

        HBox row1 = new HBox(10, new Label("Bản rõ 16 ký tự:"), txtAesInput, btnEncCustom);
        row1.setAlignment(Pos.CENTER_LEFT);
        HBox row2 = new HBox(10, btnEncSample, btnDecrypt);

        VBox box = new VBox(14, row1, row2, lblAesCipherHex, lblAesPlainHex);
        box.setPadding(new Insets(18));
        return box;
    }

    private Node createTab4Random() {
        Button btnGen = createButton("🎲 Sinh 10 byte ngẫu nhiên (00 00 01 02)", "#0284c7");
        btnGen.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, RandomDataApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, RandomDataApplet.INS_RANDOM, (byte) 0x01, (byte) 0x02);
            txtRandomLog.appendText(String.format(">> 00 00 01 02\n<< %s | SW: %s\n\n",
                    CardTerminalHelper.toHex(resp.getData()), CardTerminalHelper.toHexWord(resp.getSW())));
        });

        txtRandomLog = createLogArea(15);
        VBox box = new VBox(12, btnGen, new Label("Các chuỗi ngẫu nhiên sinh ra từ RandomData (ALG_PSEUDO_RANDOM):"), txtRandomLog);
        box.setPadding(new Insets(18));
        return box;
    }

    private void runShaHash(String aid, boolean customInput, String label) {
        CardTerminalHelper.selectApplet(simulator, aid);
        ResponseAPDU resp;
        if (customInput) {
            resp = CardTerminalHelper.sendStringCommand(simulator, (byte) 0x00, ShaDigestApplet.INS_HASH, (byte) 0x00, (byte) 0x00, txtHashInput.getText());
        } else {
            resp = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, ShaDigestApplet.INS_HASH, (byte) 0x01, (byte) 0x02);
        }
        txtHashResult.appendText(String.format("[%s | AID: %s]\nSHA-1 (%d byte): %s | SW: %s\n\n",
                label, aid, resp.getData().length, CardTerminalHelper.toHex(resp.getData()), CardTerminalHelper.toHexWord(resp.getSW())));
    }

    private void runRsaVerify(byte ins) {
        CardTerminalHelper.selectApplet(simulator, RsaSignatureApplet.AID_HEX);
        ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, ins, (byte) 0x01, (byte) 0x02);
        byte[] data = resp.getData();
        boolean valid = (data.length > 0 && data[0] == 1);
        lblRsaVerifyResult.setText(valid
                ? "Kết quả Verify: 01 (CHỮ KÝ HỢP LỆ - Toàn vẹn dữ liệu được đảm bảo!) | SW: " + CardTerminalHelper.toHexWord(resp.getSW())
                : "Kết quả Verify: 00 (CHỮ KÝ KHÔNG HỢP LỆ hoặc chưa ký!) | SW: " + CardTerminalHelper.toHexWord(resp.getSW()));
        lblRsaVerifyResult.setStyle(valid
                ? "-fx-font-family: 'Consolas', monospace; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #166534; -fx-background-color: #dcfce7; -fx-padding: 10 14; -fx-background-radius: 6;"
                : "-fx-font-family: 'Consolas', monospace; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #991b1b; -fx-background-color: #fee2e2; -fx-padding: 10 14; -fx-background-radius: 6;");
    }

    private void runAesEncrypt(byte[] customPlain) {
        CardTerminalHelper.selectApplet(simulator, AesCipherApplet.AID_HEX);
        ResponseAPDU resp = (customPlain == null)
                ? CardTerminalHelper.sendCommand(simulator, (byte) 0x00, AesCipherApplet.INS_ENCRYPT, (byte) 0x01, (byte) 0x02)
                : CardTerminalHelper.sendCommand(simulator, (byte) 0x00, AesCipherApplet.INS_ENCRYPT, (byte) 0x00, (byte) 0x00, customPlain);
        lblAesCipherHex.setText("Bản mã AES-128 (Hex): " + CardTerminalHelper.toHex(resp.getData())
                + "  (SW: " + CardTerminalHelper.toHexWord(resp.getSW()) + ")");
    }

    private Label createBadge(String text, String textColor, String bgColor) {
        Label lbl = new Label(text);
        lbl.setWrapText(true);
        lbl.setStyle(String.format(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 13px; -fx-font-weight: bold; "
                        + "-fx-text-fill: %s; -fx-background-color: %s; -fx-padding: 10 14; -fx-background-radius: 6;",
                textColor, bgColor));
        return lbl;
    }

    private Button createButton(String text, String bgColor) {
        Button btn = new Button(text);
        btn.setStyle(String.format(
                "-fx-background-color: %s; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 14; -fx-cursor: hand;",
                bgColor));
        return btn;
    }

    private TextArea createLogArea(int rows) {
        TextArea area = new TextArea();
        area.setEditable(false);
        area.setPrefRowCount(rows);
        area.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12px;");
        return area;
    }
}
