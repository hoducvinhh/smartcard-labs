package com.smartcard.lab5.app;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.lab5.masterPack.MasterApp;
import com.smartcard.lab5.slavePack.SlaveApp;
import com.smartcard.lab5.slavePack.SlaveApp1;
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

/**
 * ỨNG DỤNG GIAO DIỆN JAVAFX: BÀI THỰC HÀNH SỐ 5
 * Mô phỏng trực quan cơ chế chia sẻ đối tượng qua Shareable Interface Object (SIO):
 * - Tab 1 (Mục 5.4): Chia sẻ mảng giữa MasterApp và SlaveApp (Global APDU Buffer vs Firewall).
 * - Tab 2 (Mục 5.5): Gọi phương thức tinhDiem() qua SIO (Kiểu cơ bản byte & Trường static SinhVien).
 */
public class Lab5SmartCardApp extends Application {

    private CardSimulator simulator;

    // Tab 1 controls
    private Label lblArrayResult;
    private TextArea logTab1;

    // Tab 2 controls
    private TextField txtToan;
    private TextField txtVan;
    private Label lblDiemResult;
    private TextArea logTab2;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, MasterApp.AID_HEX, MasterApp.class);
        CardTerminalHelper.installApplet(simulator, SlaveApp.AID_HEX, SlaveApp.class);
        CardTerminalHelper.installApplet(simulator, SlaveApp1.AID_HEX, SlaveApp1.class);

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.getTabs().addAll(
                new Tab("Mục 5.4: Chia sẻ Mảng & Firewall", createTab1Content()),
                new Tab("Mục 5.5: Tham số SIO (tinhDiem)", createTab2Content())
        );

        Label headerTitle = new Label("BÀI THỰC HÀNH SỐ 5 – CHIA SẺ ĐỐI TƯỢNG GIỮA CÁC APPLET (SIO)");
        headerTitle.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label headerSub = new Label("MasterApp (" + MasterApp.AID_HEX + ") ↔ SlaveApp (" + SlaveApp.AID_HEX + ") & SlaveApp1 (" + SlaveApp1.AID_HEX + ")");
        headerSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");

        VBox headerBox = new VBox(4, headerTitle, headerSub);
        headerBox.setPadding(new Insets(16, 20, 12, 20));
        headerBox.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0;");

        BorderPane root = new BorderPane();
        root.setTop(headerBox);
        root.setCenter(tabPane);

        stage.setTitle("Java Card Lab 5 - Shareable Interface Object (SIO)");
        stage.setScene(new Scene(root, 960, 680));
        stage.show();
    }

    private Node createTab1Content() {
        lblArrayResult = new Label("Kết quả từ SIO MasterApp: (Chưa gọi)");
        lblArrayResult.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 14px; -fx-font-weight: bold; "
                + "-fx-text-fill: #1e40af; -fx-background-color: #dbeafe; -fx-padding: 10 14; -fx-background-radius: 6;");

        Button btnGlobal = createButton("✅ Gọi getArray(APDU buf) - Hợp lệ", "#16a34a");
        btnGlobal.setOnAction(e -> runTab1Command(SlaveApp.INS_GET_ARRAY_GLOBAL, "00 00 01 02",
                "Dùng Global APDU buffer -> Vượt Firewall hợp lệ!"));

        Button btnLocalFail = createButton("🛡 Gọi getArray(mảng riêng) - Test Firewall (6F00)", "#dc2626");
        btnLocalFail.setOnAction(e -> runTab1Command(SlaveApp.INS_GET_ARRAY_LOCAL_FAIL, "00 01 01 02",
                "Truyền mảng riêng của Slave -> Firewall chặn (6F00)!"));

        Button btnBadParam = createButton("🔒 Yêu cầu SIO với parameter=0x01 (Từ chối)", "#d97706");
        btnBadParam.setOnAction(e -> runTab1Command(SlaveApp.INS_TEST_BAD_PARAM, "00 03 01 00",
                "parameter != 0x00 -> MasterApp trả về null (SW 6982)!"));

        HBox btnRow = new HBox(10, btnGlobal, btnLocalFail, btnBadParam);

        logTab1 = createLogArea(13);
        VBox box = new VBox(12, lblArrayResult, btnRow, new Label("Nhật ký APDU (SlaveApp -> MasterApp):"), logTab1);
        box.setPadding(new Insets(18));
        return box;
    }

    private Node createTab2Content() {
        txtToan = new TextField("8");
        txtToan.setPrefWidth(80);
        txtVan = new TextField("9");
        txtVan.setPrefWidth(80);

        HBox inputRow = new HBox(12,
                new Label("Điểm Toán (hệ số 6):"), txtToan,
                new Label("Điểm Văn (hệ số 4):"), txtVan);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        lblDiemResult = new Label("Điểm TB nhận từ MasterApp.tinhDiem(): (Chưa tính)");
        lblDiemResult.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 14px; -fx-font-weight: bold; "
                + "-fx-text-fill: #166534; -fx-background-color: #dcfce7; -fx-padding: 10 14; -fx-background-radius: 6;");

        Button btnPrimitive = createButton("▶ Kịch bản 1: Truyền kiểu cơ bản byte (SlaveApp)", "#2563eb");
        btnPrimitive.setOnAction(e -> runDiemCalculation(false));

        Button btnStaticField = createButton("▶ Kịch bản 2: Dùng trường static SinhVien (SlaveApp1)", "#0d9488");
        btnStaticField.setOnAction(e -> runDiemCalculation(true));

        Button btnNonStaticFail = createButton("⚠ Kịch bản 2 Lỗi: Trường non-static (6F00)", "#dc2626");
        btnNonStaticFail.setOnAction(e -> runNonStaticFail());

        HBox btnRow = new HBox(10, btnPrimitive, btnStaticField, btnNonStaticFail);

        logTab2 = createLogArea(12);
        VBox box = new VBox(12, inputRow, lblDiemResult, btnRow, new Label("Nhật ký APDU (tinhDiem qua SIO):"), logTab2);
        box.setPadding(new Insets(18));
        return box;
    }

    private void runTab1Command(byte ins, String cmdHex, String desc) {
        CardTerminalHelper.selectApplet(simulator, SlaveApp.AID_HEX);
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, ins, (byte) 0x01, (byte) 0x02);
        String dataHex = CardTerminalHelper.toHex(resp.getData());
        String swHex = CardTerminalHelper.toHexWord(resp.getSW());

        if (resp.getSW() == 0x9000) {
            lblArrayResult.setText("Kết quả từ SIO MasterApp: " + dataHex + " (SW: 9000)");
            lblArrayResult.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 14px; -fx-font-weight: bold; "
                    + "-fx-text-fill: #166534; -fx-background-color: #dcfce7; -fx-padding: 10 14; -fx-background-radius: 6;");
        } else {
            lblArrayResult.setText("Bị chặn / Từ chối — SW: " + swHex);
            lblArrayResult.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 14px; -fx-font-weight: bold; "
                    + "-fx-text-fill: #991b1b; -fx-background-color: #fee2e2; -fx-padding: 10 14; -fx-background-radius: 6;");
        }

        logTab1.appendText(String.format(">> %s (%s)\n<< %sSW: %s\n\n",
                cmdHex, desc, (dataHex.isEmpty() ? "" : dataHex + " | "), swHex));
    }

    private void runDiemCalculation(boolean useStaticClass) {
        try {
            int toan = Integer.parseInt(txtToan.getText().trim());
            int van = Integer.parseInt(txtVan.getText().trim());

            String targetAid = useStaticClass ? SlaveApp1.AID_HEX : SlaveApp.AID_HEX;
            byte ins = useStaticClass ? SlaveApp1.INS_TINH_DIEM_STATIC : SlaveApp.INS_TINH_DIEM_PRIMITIVE;

            CardTerminalHelper.selectApplet(simulator, targetAid);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(
                    simulator, (byte) 0x00, ins, (byte) (toan & 0xFF), (byte) (van & 0xFF));

            byte[] data = resp.getData();
            String swHex = CardTerminalHelper.toHexWord(resp.getSW());
            if (resp.getSW() == 0x9000 && data.length >= 1) {
                int tb = data[0] & 0xFF;
                lblDiemResult.setText(String.format("Điểm TB nhận từ MasterApp.tinhDiem(%d, %d) = %d (Hex: %02X | SW: %s)",
                        toan, van, tb, tb, swHex));
            }

            logTab2.appendText(String.format(">> SELECT %s | 00 %02X %02X %02X\n<< %s | SW: %s\n\n",
                    targetAid, ins & 0xFF, toan & 0xFF, van & 0xFF, CardTerminalHelper.toHex(data), swHex));
        } catch (NumberFormatException ex) {
            logTab2.appendText("❌ Vui lòng nhập số nguyên hợp lệ cho điểm Toán và Văn!\n");
        }
    }

    private void runNonStaticFail() {
        CardTerminalHelper.selectApplet(simulator, SlaveApp1.AID_HEX);
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, SlaveApp1.INS_TINH_DIEM_NON_STATIC_FAIL, (byte) 0x01, (byte) 0x02);
        String swHex = CardTerminalHelper.toHexWord(resp.getSW());
        lblDiemResult.setText("Lỗi truy cập trường non-static không hợp lệ — SW: " + swHex);
        logTab2.appendText(">> SELECT " + SlaveApp1.AID_HEX + " | 00 01 01 02 (Non-static error test)\n<< SW: " + swHex + "\n\n");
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
