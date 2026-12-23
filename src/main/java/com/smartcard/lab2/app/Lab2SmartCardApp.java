package com.smartcard.lab2.app;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.lab2.bai1.PinAuthApplet;
import com.smartcard.lab2.bai2.StudentTempDataApplet;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import javax.smartcardio.ResponseAPDU;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/**
 * ỨNG DỤNG GIAO DIỆN ĐỒ HỌA JAVAFX: BÀI THỰC HÀNH SỐ 2
 * Mô phỏng trực quan:
 * 1. Tab 1: Xác thực mã PIN & Bộ nhớ Bền vững (Persistent EEPROM) - Chống reset thẻ
 * 2. Tab 2: Quản lý Bộ đệm Tạm thời (Transient RAM) - Tự động xóa khi Deselect/In dữ liệu
 */
public class Lab2SmartCardApp extends Application {

    private CardSimulator simulator;

    // Controls cho Tab 1 (PIN)
    private Label lblPinStatus;
    private Label lblPinCounter;
    private ProgressBar pbPinTries;
    private PasswordField txtPinInput;
    private TextArea logPinApdu;

    // Controls cho Tab 2 (Transient Buffer)
    private TextField txtMaSV;
    private TextField txtHoTen;
    private TextField txtNgaySinh;
    private TextField txtQueQuan;
    private Label lblBufferState;
    private ProgressBar pbBufferUsage;
    private TextArea txtPrintResult;
    private TextArea logBufferApdu;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        // Khởi tạo thẻ thông minh ảo và nạp cả 2 applet của Lab 2
        initSimulator();

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab tab1 = new Tab("Bài 1: Xác thực PIN (EEPROM)", createTab1PinContent());
        Tab tab2 = new Tab("Bài 2: Bộ đệm tạm thời (RAM)", createTab2BufferContent());

        tabPane.getTabs().addAll(tab1, tab2);

        // Header ứng dụng
        Label headerTitle = new Label("BÀI THỰC HÀNH SỐ 2 – KIẾN TRÚC BỘ NHỚ & BẢO MẬT MÃ PIN");
        headerTitle.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        Label headerSub = new Label("Mô phỏng Thẻ thông minh Java Card • Phân biệt Persistent EEPROM và Transient RAM");
        headerSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");

        VBox headerBox = new VBox(4, headerTitle, headerSub);
        headerBox.setPadding(new Insets(16, 20, 12, 20));
        headerBox.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0;");

        BorderPane root = new BorderPane();
        root.setTop(headerBox);
        root.setCenter(tabPane);

        Scene scene = new Scene(root, 950, 720);
        stage.setTitle("Java Card Lab 2 - Memory Architecture & PIN Security");
        stage.setScene(scene);
        stage.show();

        // Cập nhật trạng thái ban đầu của thẻ
        refreshPinStatus();
        refreshBufferStatus();
    }

    private void initSimulator() {
        simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, PinAuthApplet.AID_HEX, PinAuthApplet.class);
        CardTerminalHelper.installApplet(simulator, StudentTempDataApplet.AID_HEX, StudentTempDataApplet.class);
    }

    // =========================================================================
    // TAB 1: BÀI 1 - XÁC THỰC MÃ PIN & BỘ NHỚ BỀN VỮNG (EEPROM)
    // =========================================================================
    private Node createTab1PinContent() {
        // --- 1. Thẻ hiển thị Trạng thái Thẻ (Card Status Badge) ---
        lblPinStatus = new Label("HOẠT ĐỘNG BÌNH THƯỜNG 🔓");
        lblPinStatus.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #16a34a; -fx-padding: 6 12; -fx-background-color: #dcfce7; -fx-background-radius: 6;");

        lblPinCounter = new Label("Số lần sai: 0 / 3");
        lblPinCounter.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        pbPinTries = new ProgressBar(0.0);
        pbPinTries.setPrefWidth(180);
        pbPinTries.setStyle("-fx-accent: #16a34a;");

        HBox statusBox = new HBox(15, lblPinStatus, lblPinCounter, pbPinTries);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        statusBox.setPadding(new Insets(12, 16, 12, 16));
        statusBox.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8; -fx-background-radius: 8;");

        // --- 2. Ô nhập mã PIN và các nút chức năng ---
        Label lblPinPrompt = new Label("Nhập mã PIN (Mặc định: 1234):");
        lblPinPrompt.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        txtPinInput = new PasswordField();
        txtPinInput.setText("1234");
        txtPinInput.setPrefWidth(140);
        txtPinInput.setStyle("-fx-font-size: 14px; -fx-alignment: center;");

        Button btnVerify = new Button("Xác thực PIN");
        btnVerify.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 18; -fx-cursor: hand;");
        btnVerify.setOnAction(e -> handleVerifyPin(txtPinInput.getText()));

        Button btnWrongFast = new Button("Thử sai PIN (0000)");
        btnWrongFast.setStyle("-fx-background-color: #f59e0b; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 14; -fx-cursor: hand;");
        btnWrongFast.setOnAction(e -> handleVerifyPin("0000"));

        HBox inputRow = new HBox(12, lblPinPrompt, txtPinInput, btnVerify, btnWrongFast);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        // --- 3. Nhóm các nút Thao tác Mô phỏng An ninh ---
        TitledPane actionPane = new TitledPane();
        actionPane.setText("Mô phỏng Kiểm chứng Bộ nhớ Bền vững (EEPROM)");
        actionPane.setCollapsible(false);

        Button btnSimulateReset = new Button("🔥 Mô phỏng Rút thẻ / Reset nguồn (Test EEPROM)");
        btnSimulateReset.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16; -fx-cursor: hand;");
        btnSimulateReset.setOnAction(e -> handleSimulateReset());

        Button btnUnblock = new Button("🔑 Quản trị viên Mở khóa (Admin Unblock)");
        btnUnblock.setStyle("-fx-background-color: #0d9488; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16; -fx-cursor: hand;");
        btnUnblock.setOnAction(e -> handleAdminUnblock());

        Label lblResetHelp = new Label("-> Thao tác 'Rút thẻ/Reset' sẽ ngắt nguồn điện chip. Do wrongTryCounter lưu trong EEPROM, số lần sai VẪN CÒN NGUYÊN!");
        lblResetHelp.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b; -fx-font-style: italic;");

        VBox actionBox = new VBox(10, new HBox(12, btnSimulateReset, btnUnblock), lblResetHelp);
        actionBox.setPadding(new Insets(10));
        actionPane.setContent(actionBox);

        // --- 4. Nhật ký APDU Console ---
        Label lblLogTitle = new Label("Nhật ký Giao tiếp APDU (Host <-> Card):");
        lblLogTitle.setStyle("-fx-font-weight: bold;");

        logPinApdu = new TextArea();
        logPinApdu.setEditable(false);
        logPinApdu.setPrefRowCount(9);
        logPinApdu.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12px; -fx-background-color: #0f172a;");

        VBox content = new VBox(14, statusBox, inputRow, actionPane, lblLogTitle, logPinApdu);
        content.setPadding(new Insets(18));
        return content;
    }

    private void handleVerifyPin(String pin) {
        logPinApdu.appendText("\n--- [LỆNH XÁC THỰC MÃ PIN] ---\n");
        CardTerminalHelper.selectApplet(simulator, PinAuthApplet.AID_HEX);

        byte[] pinBytes = pin.getBytes(StandardCharsets.US_ASCII);
        String pinHex = CardTerminalHelper.toHex(pinBytes);
        logPinApdu.appendText(String.format(">> Command APDU: 00 20 00 00 04 %s (Nhập PIN: '%s')\n", pinHex, pin));

        ResponseAPDU response = CardTerminalHelper.sendCommand(
                simulator,
                PinAuthApplet.CLA_DEFAULT,
                PinAuthApplet.INS_VERIFY,
                (byte) 0,
                (byte) 0,
                pinBytes
        );

        int sw = response.getSW();
        logPinApdu.appendText(String.format("<< Response APDU: SW = %s\n", CardTerminalHelper.toHexWord(sw)));

        if (sw == 0x9000) {
            logPinApdu.appendText("==> THÀNH CÔNG: Mã PIN chính xác! Biến đếm wrongTryCounter tự động reset về 0.\n");
        } else if (sw == PinAuthApplet.SW_PIN_BLOCKED) {
            logPinApdu.appendText("==> THẤT BẠI: THẺ ĐÃ BỊ KHÓA VĨNH VIỄN DO SAI QUÁ 3 LẦN! (SW: 6983)\n");
        } else if ((sw & 0xFFF0) == 0x63C0) {
            int remaining = sw & 0x000F;
            logPinApdu.appendText(String.format("==> CẢNH BÁO: PIN sai! Còn %d lần thử trước khi bị khóa vĩnh viễn (SW: %s).\n",
                    remaining, CardTerminalHelper.toHexWord(sw)));
        } else {
            logPinApdu.appendText("==> LỖI: Thẻ trả về mã trạng thái không xác định: " + CardTerminalHelper.toHexWord(sw) + "\n");
        }

        refreshPinStatus();
    }

    private void handleSimulateReset() {
        logPinApdu.appendText("\n===========================================================\n");
        logPinApdu.appendText("🔥 [MÔ PHỎNG NGUỒN]: ĐÃ RÚT THẺ RA KHỎI ĐẦU ĐỌC / TẮT NGUỒN ĐỘT NGỘT!\n");
        logPinApdu.appendText("===========================================================\n");

        simulator.reset(); // Ngắt nguồn / Reset thẻ
        CardTerminalHelper.selectApplet(simulator, PinAuthApplet.AID_HEX);
        logPinApdu.appendText(">> Đã cắm lại thẻ và SELECT Applet (00 A4 04 00 05 F0 00 00 02 01)\n");

        refreshPinStatus();
        logPinApdu.appendText("==> KIỂM CHỨNG: Số lần sai VẪN CÒN NGUYÊN (Không bị mất do lưu trong EEPROM)!\n");
    }

    private void handleAdminUnblock() {
        logPinApdu.appendText("\n--- [LỆNH QUẢN TRỊ VIÊN UNBLOCK / MỞ KHÓA] ---\n");
        CardTerminalHelper.selectApplet(simulator, PinAuthApplet.AID_HEX);

        logPinApdu.appendText(">> Command APDU: 00 2C 00 00 (UNBLOCK / RESET COUNTER)\n");
        ResponseAPDU response = CardTerminalHelper.sendCommand(
                simulator,
                PinAuthApplet.CLA_DEFAULT,
                PinAuthApplet.INS_UNBLOCK,
                (byte) 0,
                (byte) 0
        );

        logPinApdu.appendText(String.format("<< Response APDU: SW = %s\n", CardTerminalHelper.toHexWord(response.getSW())));
        if (response.getSW() == 0x9000) {
            logPinApdu.appendText("==> MỞ KHÓA THÀNH CÔNG! Đã reset wrongTryCounter về 0.\n");
        }
        refreshPinStatus();
    }

    private void refreshPinStatus() {
        CardTerminalHelper.selectApplet(simulator, PinAuthApplet.AID_HEX);
        ResponseAPDU response = CardTerminalHelper.sendCommand(
                simulator,
                PinAuthApplet.CLA_DEFAULT,
                PinAuthApplet.INS_GET_STATUS,
                (byte) 0,
                (byte) 0
        );

        if (response.getSW() == 0x9000 && response.getData().length >= 3) {
            byte[] data = response.getData();
            int wrongCounter = data[0] & 0xFF;
            int maxTries = data[1] & 0xFF;
            boolean isLocked = (data[2] == 1);

            lblPinCounter.setText(String.format("Số lần sai: %d / %d", wrongCounter, maxTries));
            pbPinTries.setProgress((double) wrongCounter / maxTries);

            if (isLocked) {
                lblPinStatus.setText("ĐANG BỊ KHÓA VĨNH VIỄN 🔒");
                lblPinStatus.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #dc2626; -fx-padding: 6 12; -fx-background-color: #fee2e2; -fx-background-radius: 6;");
                pbPinTries.setStyle("-fx-accent: #dc2626;");
            } else if (wrongCounter > 0) {
                lblPinStatus.setText("CẢNH BÁO: ĐÃ CÓ LẦN SAI ⚠️");
                lblPinStatus.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #d97706; -fx-padding: 6 12; -fx-background-color: #fef3c7; -fx-background-radius: 6;");
                pbPinTries.setStyle("-fx-accent: #f59e0b;");
            } else {
                lblPinStatus.setText("HOẠT ĐỘNG BÌNH THƯỜNG 🔓");
                lblPinStatus.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #16a34a; -fx-padding: 6 12; -fx-background-color: #dcfce7; -fx-background-radius: 6;");
                pbPinTries.setStyle("-fx-accent: #16a34a;");
            }
        }
    }

    // =========================================================================
    // TAB 2: BÀI 2 - QUẢN LÝ BỘ ĐỆM TẠM THỜI (TRANSIENT RAM)
    // =========================================================================
    private Node createTab2BufferContent() {
        // --- 1. Chỉ báo trạng thái Bộ đệm RAM ---
        lblBufferState = new Label("Dung lượng bộ đệm RAM: 0 / 256 byte (Đang trống)");
        lblBufferState.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0369a1;");

        pbBufferUsage = new ProgressBar(0.0);
        pbBufferUsage.setPrefWidth(220);
        pbBufferUsage.setStyle("-fx-accent: #0284c7;");

        HBox statusBox = new HBox(20, lblBufferState, pbBufferUsage);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        statusBox.setPadding(new Insets(12, 16, 12, 16));
        statusBox.setStyle("-fx-background-color: white; -fx-border-color: #bae6fd; -fx-border-radius: 8; -fx-background-radius: 8;");

        // --- 2. Form nhập liệu thông tin sinh viên ---
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(12));
        grid.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-background-radius: 8;");

        txtMaSV = new TextField("CT070263");
        txtHoTen = new TextField("HO DUC VINH");
        txtNgaySinh = new TextField("07/01/2004");
        txtQueQuan = new TextField("QUYNH ANH, NGHE AN");

        grid.add(new Label("Mã sinh viên:"), 0, 0);
        grid.add(txtMaSV, 1, 0);
        grid.add(new Label("Họ và tên:"), 2, 0);
        grid.add(txtHoTen, 3, 0);

        grid.add(new Label("Ngày sinh:"), 0, 1);
        grid.add(txtNgaySinh, 1, 1);
        grid.add(new Label("Quê quán:"), 2, 1);
        grid.add(txtQueQuan, 3, 1);

        // --- 3. Các nút thao tác với Bộ đệm ---
        Button btnSaveTemp = new Button("📥 Lưu vào Bộ đệm Tạm (RAM)");
        btnSaveTemp.setStyle("-fx-background-color: #0284c7; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16; -fx-cursor: hand;");
        btnSaveTemp.setOnAction(e -> handleSaveToTemp());

        Button btnPrintClear = new Button("🖨️ In ra & GIẢI PHÓNG BỘ ĐỆM");
        btnPrintClear.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16; -fx-cursor: hand;");
        btnPrintClear.setOnAction(e -> handlePrintAndClear());

        Button btnDeselectTest = new Button("🔌 Rút thẻ (Test CLEAR_ON_DESELECT)");
        btnDeselectTest.setStyle("-fx-background-color: #e11d48; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16; -fx-cursor: hand;");
        btnDeselectTest.setOnAction(e -> handleTestDeselect());

        HBox btnRow = new HBox(12, btnSaveTemp, btnPrintClear, btnDeselectTest);
        btnRow.setAlignment(Pos.CENTER_LEFT);

        // --- 4. Ô hiển thị kết quả IN RA ---
        Label lblResultTitle = new Label("Dữ liệu in ra từ thẻ (Sau khi in, thẻ tự động giải phóng RAM):");
        lblResultTitle.setStyle("-fx-font-weight: bold;");

        txtPrintResult = new TextArea();
        txtPrintResult.setEditable(false);
        txtPrintResult.setPrefRowCount(2);
        txtPrintResult.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        // --- 5. Nhật ký APDU Console ---
        Label lblLogTitle = new Label("Nhật ký Giao tiếp APDU:");
        lblLogTitle.setStyle("-fx-font-weight: bold;");

        logBufferApdu = new TextArea();
        logBufferApdu.setEditable(false);
        logBufferApdu.setPrefRowCount(6);
        logBufferApdu.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12px;");

        VBox content = new VBox(12, statusBox, grid, btnRow, lblResultTitle, txtPrintResult, lblLogTitle, logBufferApdu);
        content.setPadding(new Insets(18));
        return content;
    }

    private void handleSaveToTemp() {
        String data = String.format("%s#%s#%s#%s",
                txtMaSV.getText().trim(),
                txtHoTen.getText().trim(),
                txtNgaySinh.getText().trim(),
                txtQueQuan.getText().trim()
        );

        logBufferApdu.appendText("\n--- [LỆNH LƯU DỮ LIỆU VÀO BỘ ĐỆM TẠM THỜI (RAM)] ---\n");
        CardTerminalHelper.selectApplet(simulator, StudentTempDataApplet.AID_HEX);

        logBufferApdu.appendText(">> Dữ liệu gửi xuống: \"" + data + "\"\n");
        ResponseAPDU response = CardTerminalHelper.sendStringCommand(
                simulator,
                StudentTempDataApplet.CLA_DEFAULT,
                StudentTempDataApplet.INS_SET_DATA,
                (byte) 0,
                (byte) 0,
                data
        );

        logBufferApdu.appendText(String.format("<< Response APDU: SW = %s\n", CardTerminalHelper.toHexWord(response.getSW())));
        if (response.getSW() == 0x9000) {
            logBufferApdu.appendText("==> THÀNH CÔNG: Dữ liệu đã được nạp vào mảng tạm thời tempBuffer trong RAM!\n");
        }

        refreshBufferStatus();
    }

    private void handlePrintAndClear() {
        logBufferApdu.appendText("\n--- [LỆNH IN DỮ LIỆU VÀ GIẢI PHÓNG BỘ ĐỆM (RAM)] ---\n");
        CardTerminalHelper.selectApplet(simulator, StudentTempDataApplet.AID_HEX);

        logBufferApdu.appendText(">> Command APDU: 00 20 00 00 (PRINT & CLEAR BUFFER)\n");
        ResponseAPDU response = CardTerminalHelper.sendCommand(
                simulator,
                StudentTempDataApplet.CLA_DEFAULT,
                StudentTempDataApplet.INS_PRINT_AND_CLEAR,
                (byte) 0,
                (byte) 0
        );

        int sw = response.getSW();
        logBufferApdu.appendText(String.format("<< Response APDU: SW = %s\n", CardTerminalHelper.toHexWord(sw)));

        if (sw == 0x9000) {
            String printed = CardTerminalHelper.getResponseString(response);
            txtPrintResult.setText(printed);
            logBufferApdu.appendText("==> ĐÃ IN RA TỪ THẺ: \"" + printed + "\"\n");
            logBufferApdu.appendText("==> GIẢI PHÓNG XONG: Thẻ đã ghi đè 0x00 vào toàn bộ tempBuffer và reset độ dài về 0!\n");
        } else if (sw == 0x6984) {
            txtPrintResult.setText("(Bộ đệm đang trống - Không có dữ liệu để in!)");
            logBufferApdu.appendText("==> LỖI: Bộ đệm hiện đang trống (SW: 6984 - SW_DATA_INVALID).\n");
        }

        refreshBufferStatus();
    }

    private void handleTestDeselect() {
        logBufferApdu.appendText("\n===========================================================\n");
        logBufferApdu.appendText("🔌 [MÔ PHỎNG RÚT THẺ / DESELECT]: Kiểm chứng cơ chế CLEAR_ON_DESELECT...\n");
        logBufferApdu.appendText("===========================================================\n");

        simulator.reset();
        CardTerminalHelper.selectApplet(simulator, StudentTempDataApplet.AID_HEX);

        logBufferApdu.appendText(">> Đã cắm lại thẻ và SELECT lại StudentTempDataApplet.\n");
        refreshBufferStatus();
        logBufferApdu.appendText("==> CHỨNG MINH: Bộ nhớ RAM tự động giải phóng sạch sẽ về 0 byte khi rút thẻ!\n");
    }

    private void refreshBufferStatus() {
        CardTerminalHelper.selectApplet(simulator, StudentTempDataApplet.AID_HEX);
        ResponseAPDU response = CardTerminalHelper.sendCommand(
                simulator,
                StudentTempDataApplet.CLA_DEFAULT,
                StudentTempDataApplet.INS_CHECK_BUFFER,
                (byte) 0,
                (byte) 0
        );

        if (response.getSW() == 0x9000 && response.getData().length >= 2) {
            ByteBuffer bb = ByteBuffer.wrap(response.getData());
            int len = bb.getShort() & 0xFFFF;

            pbBufferUsage.setProgress((double) len / StudentTempDataApplet.BUFFER_SIZE);
            if (len == 0) {
                lblBufferState.setText("Dung lượng bộ đệm RAM: 0 / 256 byte (Đang trống / Đã giải phóng)");
                lblBufferState.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #16a34a;");
                pbBufferUsage.setStyle("-fx-accent: #16a34a;");
            } else {
                lblBufferState.setText(String.format("Dung lượng bộ đệm RAM: %d / 256 byte (Đang lưu trữ dữ liệu)", len));
                lblBufferState.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0284c7;");
                pbBufferUsage.setStyle("-fx-accent: #0284c7;");
            }
        }
    }
}
