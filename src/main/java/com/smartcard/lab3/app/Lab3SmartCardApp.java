package com.smartcard.lab3.app;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.lab3.bai1.TransactionArrayApplet;
import com.smartcard.lab3.bai2.TransactionScopeApplet;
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
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import javax.smartcardio.ResponseAPDU;
import java.util.Arrays;

/**
 * ỨNG DỤNG GIAO DIỆN JAVAFX: BÀI THỰC HÀNH SỐ 3
 * Trực quan hóa Thao tác Nguyên tố và Giao dịch (Transaction) trong Java Card:
 * - Tab 1: Bài 1 (Mục 3.2 - Applet1) - Hủy nửa đầu (abort) và Commit nửa sau trên mảng Persistent.
 * - Tab 2: Bài 2 (Mục 3.3) - So sánh Persistent vs Transient vs Biến cục bộ khi abortTransaction().
 */
public class Lab3SmartCardApp extends Application {

    private CardSimulator simulator;

    // Tab 1 controls
    private Label lblBuffer1Hex;
    private Label lblBuffer2Hex;
    private TextArea logTab1;

    // Tab 2 controls
    private Label lblScopeBuffer1;
    private Label lblScopeBuffer2;
    private Label lblScopeLocal;
    private TextArea logTab2;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, TransactionArrayApplet.AID_HEX, TransactionArrayApplet.class);
        CardTerminalHelper.installApplet(simulator, TransactionScopeApplet.AID_HEX, TransactionScopeApplet.class);

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.getTabs().addAll(
                new Tab("Bài 1: Giao dịch Mảng (Mục 3.2)", createTab1Content()),
                new Tab("Bài 2: Persistent vs Transient vs Local (Mục 3.3)", createTab2Content())
        );

        Label headerTitle = new Label("BÀI THỰC HÀNH SỐ 3 – THAO TÁC NGUYÊN TỐ VÀ GIAO DỊCH");
        headerTitle.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label headerSub = new Label("Mô phỏng beginTransaction() / abortTransaction() / commitTransaction() trên Java Card");
        headerSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");

        VBox headerBox = new VBox(4, headerTitle, headerSub);
        headerBox.setPadding(new Insets(16, 20, 12, 20));
        headerBox.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0;");

        BorderPane root = new BorderPane();
        root.setTop(headerBox);
        root.setCenter(tabPane);

        stage.setTitle("Java Card Lab 3 - Atomicity & Transactions");
        stage.setScene(new Scene(root, 960, 680));
        stage.show();

        refreshBuffer2(false);
    }

    private Node createTab1Content() {
        lblBuffer1Hex = createHexBadge("buffer1 (Nguồn - EEPROM): 00 01 02 03 04 05 06 07 08 09", "#1e40af", "#dbeafe");
        lblBuffer2Hex = createHexBadge("buffer2 (Đích - EEPROM):   00 00 00 00 00 00 00 00 00 00", "#166534", "#dcfce7");

        VBox memoryCard = new VBox(10, lblBuffer1Hex, lblBuffer2Hex);
        memoryCard.setPadding(new Insets(14));
        memoryCard.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8; -fx-background-radius: 8;");

        Button btnRunPartial = createButton("▶ Chạy Giao dịch (Hủy i=0..5, Commit i=6..9)", "#2563eb");
        btnRunPartial.setOnAction(e -> handleTab1Send(TransactionArrayApplet.INS_TRANSACTION, "00 00 01 02",
                "Chạy giao dịch: i=0..5 bị abortTransaction() hoàn tác về 00; i=6..9 commit!"));

        Button btnRunCommitAll = createButton("✔ Ví dụ 1: Commit toàn bộ 10 phần tử", "#0d9488");
        btnRunCommitAll.setOnAction(e -> handleTab1Send(TransactionArrayApplet.INS_COMMIT_ALL, "00 02 00 00",
                "Commit toàn phần: cả 10 phần tử được sao chép nguyên tử sang buffer2."));

        Button btnReadBuffer2 = createButton("📤 Đọc buffer2 (00 01 01 02)", "#475569");
        btnReadBuffer2.setOnAction(e -> refreshBuffer2(true));

        Button btnReset = createButton("↺ Đặt lại buffer2 về 00", "#dc2626");
        btnReset.setOnAction(e -> handleTab1Send(TransactionArrayApplet.INS_RESET_DATA, "00 03 00 00",
                "Đã xóa buffer2 về toàn 0x00."));

        HBox row1 = new HBox(10, btnRunPartial, btnRunCommitAll);
        HBox row2 = new HBox(10, btnReadBuffer2, btnReset);

        logTab1 = createLogArea(11);
        VBox box = new VBox(12, memoryCard, row1, row2, new Label("Nhật ký APDU Bài 1:"), logTab1);
        box.setPadding(new Insets(18));
        return box;
    }

    private Node createTab2Content() {
        lblScopeBuffer1 = createHexBadge("buffer1 (Persistent EEPROM - 3 byte): (Chưa chạy)", "#991b1b", "#fee2e2");
        lblScopeBuffer2 = createHexBadge("buffer2 (Transient RAM - 3 byte):     (Chưa chạy)", "#1e40af", "#dbeafe");
        lblScopeLocal = createHexBadge("a_local (Biến cục bộ Stack - 1 byte): (Chưa chạy)", "#6b21a8", "#f3e8ff");

        VBox resultBox = new VBox(10, lblScopeBuffer1, lblScopeBuffer2, lblScopeLocal);
        resultBox.setPadding(new Insets(14));
        resultBox.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8; -fx-background-radius: 8;");

        Button btnTestAbort = createButton("⚡ Chạy Test abortTransaction() (00 00 01 02)", "#dc2626");
        btnTestAbort.setOnAction(e -> handleTab2Run(TransactionScopeApplet.INS_TEST_ABORT, "00 00 01 02", true));

        Button btnTestCommit = createButton("✔ Đối chiếu commitTransaction() (00 01 01 02)", "#16a34a");
        btnTestCommit.setOnAction(e -> handleTab2Run(TransactionScopeApplet.INS_TEST_COMMIT, "00 01 01 02", false));

        Label lblNote = new Label("-> Khi abortTransaction(): CHỈ buffer1 (Persistent) bị hoàn tác về 00 00 00; buffer2 (02 04 06) và a_local (01) giữ nguyên!");
        lblNote.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b; -fx-font-style: italic;");

        HBox btnRow = new HBox(12, btnTestAbort, btnTestCommit);
        btnRow.setAlignment(Pos.CENTER_LEFT);

        logTab2 = createLogArea(11);
        VBox box = new VBox(12, resultBox, btnRow, lblNote, new Label("Nhật ký APDU Bài 2:"), logTab2);
        box.setPadding(new Insets(18));
        return box;
    }

    private void handleTab1Send(byte ins, String cmdHex, String message) {
        CardTerminalHelper.selectApplet(simulator, TransactionArrayApplet.AID_HEX);
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                simulator, TransactionArrayApplet.CLA_DEFAULT, ins, (byte) 0x01, (byte) 0x02);
        logTab1.appendText(String.format(">> %s\n<< SW: %s (%s)\n",
                cmdHex, CardTerminalHelper.toHexWord(resp.getSW()), message));
        refreshBuffer2(true);
    }

    private void refreshBuffer2(boolean logOutput) {
        CardTerminalHelper.selectApplet(simulator, TransactionArrayApplet.AID_HEX);
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                simulator, TransactionArrayApplet.CLA_DEFAULT, TransactionArrayApplet.INS_SEND, (byte) 0x01, (byte) 0x02);
        String hex = CardTerminalHelper.toHex(resp.getData());
        lblBuffer2Hex.setText("buffer2 (Đích - EEPROM):   " + hex);
        if (logOutput) {
            logTab1.appendText(String.format(">> 00 01 01 02 (INS_SEND)\n<< %s | SW: %s\n\n",
                    hex, CardTerminalHelper.toHexWord(resp.getSW())));
        }
    }

    private void handleTab2Run(byte ins, String cmdHex, boolean isAbort) {
        CardTerminalHelper.selectApplet(simulator, TransactionScopeApplet.AID_HEX);
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                simulator, TransactionScopeApplet.CLA_DEFAULT, ins, (byte) 0x01, (byte) 0x02);
        byte[] data = resp.getData();
        String fullHex = CardTerminalHelper.toHex(data);

        if (data.length == 7) {
            String b1 = CardTerminalHelper.toHex(Arrays.copyOfRange(data, 0, 3));
            String b2 = CardTerminalHelper.toHex(Arrays.copyOfRange(data, 3, 6));
            String local = CardTerminalHelper.toHex(Arrays.copyOfRange(data, 6, 7));

            lblScopeBuffer1.setText("buffer1 (Persistent EEPROM - 3 byte): " + b1 + (isAbort ? "  [BỊ HOÀN TÁC!]" : "  [ĐÃ COMMIT]"));
            lblScopeBuffer2.setText("buffer2 (Transient RAM - 3 byte):     " + b2 + "  [KHÔNG THAM GIA GIAO DỊCH]");
            lblScopeLocal.setText("a_local (Biến cục bộ Stack - 1 byte): " + local + "        [KHÔNG THAM GIA GIAO DỊCH]");
        }

        logTab2.appendText(String.format(">> %s (%s)\n<< %s | SW: %s\n\n",
                cmdHex, isAbort ? "ABORT" : "COMMIT", fullHex, CardTerminalHelper.toHexWord(resp.getSW())));
    }

    private Label createHexBadge(String text, String textColor, String bgColor) {
        Label lbl = new Label(text);
        lbl.setStyle(String.format(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 13px; -fx-font-weight: bold; "
                        + "-fx-text-fill: %s; -fx-background-color: %s; -fx-padding: 8 12; -fx-background-radius: 6;",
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
