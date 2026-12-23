package com.smartcard.lab4.app;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.licel.jcardsim.utils.AIDUtil;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.lab4.baitap.StudentGradeApplet;
import com.smartcard.lab4.vidu.InstallParamExampleApplet;
import com.smartcard.lab4.vidu.MainLab4Example;
import javacard.framework.AID;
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
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import javax.smartcardio.ResponseAPDU;
import java.nio.charset.StandardCharsets;

/**
 * ỨNG DỤNG GIAO DIỆN JAVAFX: BÀI THỰC HÀNH SỐ 4 (PHƯƠNG THỨC INSTALL)
 * - Tab 1: Ví dụ 4.4 - Truyền tham số cài đặt (AID, ID sinh viên, Số môn thi) khi install().
 * - Tab 2: Bài tập 4.5 - Quản lý bảng điểm (Nhập, In, Sửa, Xóa điểm) kèm các kiểm tra ràng buộc.
 */
public class Lab4SmartCardApp extends Application {

    // Simulator riêng cho mỗi Tab để cả hai đều dùng chuẩn AID "DIEM_THI" (4449454D5F544849)
    private CardSimulator simExample;
    private CardSimulator simGrade;

    // Tab 1 controls
    private TextField txtExAidHex;
    private TextField txtExSvId;
    private TextField txtExMaxMon;
    private Label lblExInstallBytes;
    private TextArea logTab1;

    // Tab 2 controls
    private Label lblStudentHeader;
    private TextField txtMonId;
    private TextField txtDiem;
    private Label lblGradesDisplay;
    private TextArea logTab2;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.getTabs().addAll(
                new Tab("Ví dụ 4.4: Tham số install()", createTab1Content()),
                new Tab("Bài tập 4.5: Quản lý Điểm thi", createTab2Content())
        );

        Label headerTitle = new Label("BÀI THỰC HÀNH SỐ 4 – PHƯƠNG THỨC INSTALL & THAM SỐ CÀI ĐẶT");
        headerTitle.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label headerSub = new Label("Truyền tham số AID, ID sinh viên, Số môn thi vào install() và Quản lý mảng điểm thi");
        headerSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");

        VBox headerBox = new VBox(4, headerTitle, headerSub);
        headerBox.setPadding(new Insets(16, 20, 12, 20));
        headerBox.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0;");

        BorderPane root = new BorderPane();
        root.setTop(headerBox);
        root.setCenter(tabPane);

        stage.setTitle("Java Card Lab 4 - Applet Install Parameters");
        stage.setScene(new Scene(root, 980, 700));
        stage.show();

        installExampleApplet();
        installGradeAppletDefault();
    }

    private Node createTab1Content() {
        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.setPadding(new Insets(12));
        form.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #cbd5e1; -fx-border-radius: 8; -fx-background-radius: 8;");

        txtExAidHex = new TextField(InstallParamExampleApplet.AID_HEX);
        txtExAidHex.setPrefWidth(220);
        txtExSvId = new TextField("SV01");
        txtExSvId.setPrefWidth(100);
        txtExMaxMon = new TextField("9");
        txtExMaxMon.setPrefWidth(80);

        form.add(new Label("AID (Hex - 'DIEM_THI'):"), 0, 0);
        form.add(txtExAidHex, 1, 0);
        form.add(new Label("ID Sinh viên (4 ký tự):"), 2, 0);
        form.add(txtExSvId, 3, 0);
        form.add(new Label("Số môn thi:"), 4, 0);
        form.add(txtExMaxMon, 5, 0);

        lblExInstallBytes = new Label("bArray truyền vào install(): (Chưa cài đặt)");
        lblExInstallBytes.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12px; -fx-text-fill: #1e40af; -fx-background-color: #dbeafe; -fx-padding: 8 12; -fx-background-radius: 6;");

        Button btnInstall = createButton("⚙ Cài đặt lại Applet với tham số trên", "#2563eb");
        btnInstall.setOnAction(e -> installExampleApplet());

        Button btnReadInfo = createButton("📤 Gửi 00 00 01 02 (Đọc ID & Số môn)", "#16a34a");
        btnReadInfo.setOnAction(e -> handleReadExampleInfo());

        logTab1 = createLogArea(12);
        VBox box = new VBox(12, form, lblExInstallBytes, new HBox(12, btnInstall, btnReadInfo),
                new Label("Nhật ký APDU (Ví dụ 4.4):"), logTab1);
        box.setPadding(new Insets(18));
        return box;
    }

    private Node createTab2Content() {
        lblStudentHeader = new Label("Sinh viên: SV01 | Số môn tối đa: 9 | Đã nhập: 0");
        lblStudentHeader.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0f172a; -fx-background-color: #e0f2fe; -fx-padding: 10 14; -fx-background-radius: 6;");

        txtMonId = new TextField("1");
        txtMonId.setPrefWidth(90);
        txtDiem = new TextField("8");
        txtDiem.setPrefWidth(90);

        HBox inputRow = new HBox(12,
                new Label("ID Môn học (1-255):"), txtMonId,
                new Label("Điểm thi (0-255):"), txtDiem);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        Button btnNhap = createButton("➕ Nhập điểm", "#2563eb");
        btnNhap.setOnAction(e -> handleGradeCommand(StudentGradeApplet.INS_NHAP_DIEM, "Nhập điểm"));

        Button btnSua = createButton("✏ Sửa điểm", "#d97706");
        btnSua.setOnAction(e -> handleGradeCommand(StudentGradeApplet.INS_SUA_DIEM, "Sửa điểm"));

        Button btnXoa = createButton("🗑 Xóa điểm (theo ID môn)", "#dc2626");
        btnXoa.setOnAction(e -> handleGradeCommand(StudentGradeApplet.INS_XOA_DIEM, "Xóa điểm"));

        Button btnIn = createButton("🖨 In toàn bộ điểm", "#16a34a");
        btnIn.setOnAction(e -> handleGradeCommand(StudentGradeApplet.INS_IN_DIEM, "In điểm"));

        Button btnResetCard = createButton("↺ Cài lại thẻ mới", "#64748b");
        btnResetCard.setOnAction(e -> installGradeAppletDefault());

        HBox btnRow = new HBox(10, btnNhap, btnSua, btnXoa, btnIn, btnResetCard);

        lblGradesDisplay = new Label("Bảng điểm trong diemThi[]: (Trống)");
        lblGradesDisplay.setWrapText(true);
        lblGradesDisplay.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #166534; -fx-background-color: #dcfce7; -fx-padding: 10 14; -fx-background-radius: 6;");

        logTab2 = createLogArea(10);
        VBox box = new VBox(12, lblStudentHeader, inputRow, btnRow, lblGradesDisplay,
                new Label("Nhật ký APDU (Bài tập 4.5):"), logTab2);
        box.setPadding(new Insets(18));
        return box;
    }

    private void installExampleApplet() {
        try {
            String aidHex = txtExAidHex.getText().trim().replaceAll("\\s+", "");
            String svId = (txtExSvId.getText().trim() + "    ").substring(0, 4);
            int maxMon = Integer.parseInt(txtExMaxMon.getText().trim());

            byte[] aidBytes = MainLab4Example.hexToBytes(aidHex);
            byte[] svBytes = svId.getBytes(StandardCharsets.US_ASCII);
            byte[] appData = new byte[] { svBytes[0], svBytes[1], svBytes[2], svBytes[3], (byte) (maxMon & 0xFF) };
            byte[] params = MainLab4Example.buildInstallParams(aidBytes, appData);

            simExample = new CardSimulator();
            AID aid = AIDUtil.create(aidHex);
            simExample.installApplet(aid, InstallParamExampleApplet.class, params, (short) 0, (byte) params.length);
            simExample.selectApplet(aid);

            lblExInstallBytes.setText("bArray truyền vào install(): " + CardTerminalHelper.toHex(params));
            logTab1.appendText(String.format("⚙ Đã cài đặt Applet AID=%s | ID='%s' | Số môn=%d\n", aidHex, svId, maxMon));
        } catch (Exception ex) {
            logTab1.appendText("❌ Lỗi tham số cài đặt: " + ex.getMessage() + "\n");
        }
    }

    private void handleReadExampleInfo() {
        String aidHex = txtExAidHex.getText().trim().replaceAll("\\s+", "");
        CardTerminalHelper.selectApplet(simExample, aidHex);
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                simExample, (byte) 0x00, InstallParamExampleApplet.INS_GET_INFO, (byte) 0x01, (byte) 0x02);
        byte[] data = resp.getData();
        logTab1.appendText(">> 00 00 01 02\n<< " + CardTerminalHelper.toHex(data) + " " + CardTerminalHelper.toHexWord(resp.getSW()));
        if (data.length == 5) {
            logTab1.appendText(String.format("  (ID='%s', Số môn=%d)\n\n",
                    new String(data, 0, 4, StandardCharsets.US_ASCII), data[4] & 0xFF));
        } else {
            logTab1.appendText("\n");
        }
    }

    private void installGradeAppletDefault() {
        byte[] aidBytes = MainLab4Example.hexToBytes(StudentGradeApplet.AID_HEX);
        byte[] appData = new byte[] { 'S', 'V', '0', '1', 0x09 };
        byte[] params = MainLab4Example.buildInstallParams(aidBytes, appData);

        simGrade = new CardSimulator();
        AID aid = AIDUtil.create(StudentGradeApplet.AID_HEX);
        simGrade.installApplet(aid, StudentGradeApplet.class, params, (short) 0, (byte) params.length);
        simGrade.selectApplet(aid);

        lblGradesDisplay.setText("Bảng điểm trong diemThi[]: (Trống)");
        logTab2.appendText("⚙ Đã cài đặt mới StudentGradeApplet (AID=4449454D5F544849, ID='SV01', Max=9 môn).\n");
        refreshGradeHeader();
    }

    private void handleGradeCommand(byte ins, String label) {
        try {
            int monId = (ins == StudentGradeApplet.INS_IN_DIEM) ? 0 : Integer.parseInt(txtMonId.getText().trim());
            int diem = (ins == StudentGradeApplet.INS_IN_DIEM || ins == StudentGradeApplet.INS_XOA_DIEM)
                    ? 0
                    : Integer.parseInt(txtDiem.getText().trim());

            CardTerminalHelper.selectApplet(simGrade, StudentGradeApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(
                    simGrade, StudentGradeApplet.CLA_DEFAULT, ins, (byte) (monId & 0xFF), (byte) (diem & 0xFF));

            String cmdHex = String.format("00 %02X %02X %02X", ins & 0xFF, monId & 0xFF, diem & 0xFF);
            int sw = resp.getSW();
            byte[] data = resp.getData();

            logTab2.appendText(String.format(">> %s (%s)\n<< %sSW: %s\n",
                    cmdHex, label, (data.length > 0 ? CardTerminalHelper.toHex(data) + " | " : ""),
                    CardTerminalHelper.toHexWord(sw)));

            if (sw == 0x9000) {
                lblGradesDisplay.setText("Bảng điểm trong diemThi[]: " + formatGradesList(data));
            } else if (sw == 0x6A80) {
                logTab2.appendText("❌ Lỗi 6A80: ID môn học đã tồn tại (không được trùng)!\n");
            } else if (sw == 0x6A84) {
                logTab2.appendText("❌ Lỗi 6A84: Số điểm nhập vào không được vượt quá số môn thi!\n");
            } else if (sw == 0x6A83) {
                logTab2.appendText("❌ Lỗi 6A83: Không tìm thấy ID môn học cần sửa/xóa!\n");
            }
            logTab2.appendText("\n");
            refreshGradeHeader();
        } catch (NumberFormatException ex) {
            logTab2.appendText("❌ Vui lòng nhập số nguyên hợp lệ cho ID môn và Điểm!\n");
        }
    }

    private void refreshGradeHeader() {
        CardTerminalHelper.selectApplet(simGrade, StudentGradeApplet.AID_HEX);
        ResponseAPDU infoResp = CardTerminalHelper.sendCommand(
                simGrade, StudentGradeApplet.CLA_DEFAULT, StudentGradeApplet.INS_GET_INFO, (byte) 0, (byte) 0);
        byte[] info = infoResp.getData();
        if (info.length == 6) {
            String svId = new String(info, 0, 4, StandardCharsets.US_ASCII);
            int maxMon = info[4] & 0xFF;
            int daNhap = info[5] & 0xFF;
            lblStudentHeader.setText(String.format("Sinh viên: %s  |  Số môn tối đa: %d  |  Đã nhập: %d/%d",
                    svId, maxMon, daNhap, maxMon));
        }
    }

    private String formatGradesList(byte[] data) {
        if (data == null || data.length < 2) {
            return "(Trống)";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 1 < data.length; i += 2) {
            if (i > 0) {
                sb.append("  |  ");
            }
            sb.append(String.format("Môn 0x%02X (%d): %dđ", data[i] & 0xFF, data[i] & 0xFF, data[i + 1] & 0xFF));
        }
        return sb.toString();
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
