package com.smartcard.lab1.app;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.bai3.CalculatorApplet;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.lab1.bai1.KmaHelloApplet;
import com.smartcard.lab1.bai2.FixedInfoApplet;
import com.smartcard.lab1.bai3.AreaApplet;
import com.smartcard.lab1.bai4.StudentStringLab1Applet;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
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
import java.nio.ByteBuffer;

/**
 * ỨNG DỤNG GIAO DIỆN JAVAFX: BÀI TẬP BÀI THỰC HÀNH SỐ 1 (LAB 1)
 * 5 Tab:
 * - Luyện tập: Máy tính bỏ túi (+, -, *, /)
 * - Bài 1: In chữ "Xin chao, KMA"
 * - Bài 2: 3 chức năng fix sẵn (Họ tên, Ngày sinh, Cả hai)
 * - Bài 3: Tính diện tích Hình vuông & Hình chữ nhật
 * - Bài 4: Nhập chuỗi thông tin sinh viên và in riêng lẻ / cả chuỗi
 */
public class Lab1SmartCardApp extends Application {

    private CardSimulator simulator;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, CalculatorApplet.AID_HEX, CalculatorApplet.class);
        CardTerminalHelper.installApplet(simulator, KmaHelloApplet.AID_HEX, KmaHelloApplet.class);
        CardTerminalHelper.installApplet(simulator, FixedInfoApplet.AID_HEX, FixedInfoApplet.class);
        CardTerminalHelper.installApplet(simulator, AreaApplet.AID_HEX, AreaApplet.class);
        CardTerminalHelper.installApplet(simulator, StudentStringLab1Applet.AID_HEX, StudentStringLab1Applet.class);

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.getTabs().addAll(
                new Tab("Luyện tập: Máy tính", createCalcTab()),
                new Tab("Bài 1: Xin chao, KMA", createBai1Tab()),
                new Tab("Bài 2: Fix sẵn", createBai2Tab()),
                new Tab("Bài 3: Diện tích", createBai3Tab()),
                new Tab("Bài 4: Chuỗi SV", createBai4Tab())
        );

        Label title = new Label("BÀI THỰC HÀNH SỐ 1 – TÌM HIỂU VỀ APDU (LAB 1)");
        title.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label sub = new Label("Luyện tập Máy tính bỏ túi • Bài 1 (KMA) • Bài 2 (Fix sẵn) • Bài 3 (Diện tích Vuông/CN) • Bài 4 (Chuỗi SV)");
        sub.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");

        VBox header = new VBox(4, title, sub);
        header.setPadding(new Insets(16, 20, 12, 20));
        header.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0;");

        BorderPane root = new BorderPane();
        root.setTop(header);
        root.setCenter(tabPane);

        stage.setTitle("Java Card Lab 1 - APDU Practice");
        stage.setScene(new Scene(root, 960, 680));
        stage.show();
    }

    private Node createCalcTab() {
        TextField txtA = new TextField("15");
        txtA.setPrefWidth(80);
        ComboBox<String> cbOp = new ComboBox<>();
        cbOp.getItems().addAll("+", "-", "*", "/");
        cbOp.setValue("+");
        TextField txtB = new TextField("5");
        txtB.setPrefWidth(80);

        Label lblRes = createBadge("Kết quả từ thẻ: (Chưa tính)", "#1e40af", "#dbeafe");
        TextArea log = createLogArea(12);

        Button btnCalc = createButton("▶ Tính trên thẻ", "#2563eb");
        btnCalc.setOnAction(e -> {
            try {
                short a = Short.parseShort(txtA.getText().trim());
                short b = Short.parseShort(txtB.getText().trim());
                String op = cbOp.getValue();
                byte ins = "+".equals(op) ? CalculatorApplet.INS_ADD
                        : "-".equals(op) ? CalculatorApplet.INS_SUB
                        : "*".equals(op) ? CalculatorApplet.INS_MUL
                        : CalculatorApplet.INS_DIV;

                byte[] payload = ByteBuffer.allocate(4).putShort(a).putShort(b).array();
                CardTerminalHelper.selectApplet(simulator, CalculatorApplet.AID_HEX);
                ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, ins, (byte) 0, (byte) 0, payload);
                String sw = CardTerminalHelper.toHexWord(resp.getSW());
                if (resp.getSW() == 0x9000) {
                    String val = CardTerminalHelper.getResponseString(resp);
                    lblRes.setText(String.format("Kết quả: %d %s %d = %s (SW: %s)", a, op, b, val, sw));
                    log.appendText(String.format(">> %d %s %d (00 %02X ... %s)\n<< %s | SW: %s\n\n",
                            a, op, b, ins & 0xFF, CardTerminalHelper.toHex(payload), val, sw));
                } else {
                    lblRes.setText("Lỗi từ thẻ (SW: " + sw + " - VD: chia cho 0)");
                    log.appendText(String.format(">> %d %s %d\n<< Lỗi SW: %s\n\n", a, op, b, sw));
                }
            } catch (NumberFormatException ex) {
                log.appendText("❌ Vui lòng nhập số nguyên hợp lệ!\n");
            }
        });

        HBox row = new HBox(10, new Label("Số a:"), txtA, cbOp, new Label("Số b:"), txtB, btnCalc);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(12, row, lblRes, new Label("Nhật ký APDU:"), log);
        box.setPadding(new Insets(18));
        return box;
    }

    private Node createBai1Tab() {
        Label lblRes = createBadge("Thông điệp từ thẻ: (Chưa gọi)", "#166534", "#dcfce7");
        TextArea log = createLogArea(14);

        Button btnCall = createButton("📨 Gửi lệnh 00 01 00 00 (Xin chao, KMA)", "#16a34a");
        btnCall.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, KmaHelloApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, KmaHelloApplet.INS_XIN_CHAO, (byte) 0, (byte) 0);
            String msg = CardTerminalHelper.getResponseString(resp);
            lblRes.setText("Thông điệp từ thẻ: \"" + msg + "\" (SW: " + CardTerminalHelper.toHexWord(resp.getSW()) + ")");
            log.appendText(String.format(">> SELECT %s\n>> 00 01 00 00\n<< %s | SW: %s\n<< ASCII: \"%s\"\n\n",
                    KmaHelloApplet.AID_HEX, CardTerminalHelper.toHex(resp.getData()), CardTerminalHelper.toHexWord(resp.getSW()), msg));
        });

        VBox box = new VBox(12, btnCall, lblRes, new Label("Nhật ký APDU Bài 1:"), log);
        box.setPadding(new Insets(18));
        return box;
    }

    private Node createBai2Tab() {
        Label lblRes = createBadge("Thông tin fix sẵn từ thẻ: (Chưa đọc)", "#1e40af", "#dbeafe");
        TextArea log = createLogArea(13);

        Button b1 = createButton("1. In Họ tên (00 01 00 00)", "#2563eb");
        b1.setOnAction(e -> callFixedInfo(FixedInfoApplet.INS_GET_NAME, "Họ tên", lblRes, log));
        Button b2 = createButton("2. In Ngày sinh (00 02 00 00)", "#0d9488");
        b2.setOnAction(e -> callFixedInfo(FixedInfoApplet.INS_GET_DOB, "Ngày sinh", lblRes, log));
        Button b3 = createButton("3. In Cả hai (00 03 00 00)", "#7c3aed");
        b3.setOnAction(e -> callFixedInfo(FixedInfoApplet.INS_GET_BOTH, "Họ tên & Ngày sinh", lblRes, log));

        VBox box = new VBox(12, new HBox(10, b1, b2, b3), lblRes, new Label("Nhật ký APDU Bài 2:"), log);
        box.setPadding(new Insets(18));
        return box;
    }

    private void callFixedInfo(byte ins, String label, Label lblRes, TextArea log) {
        CardTerminalHelper.selectApplet(simulator, FixedInfoApplet.AID_HEX);
        ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, ins, (byte) 0, (byte) 0);
        String msg = CardTerminalHelper.getResponseString(resp);
        lblRes.setText(label + ": " + msg + " (SW: " + CardTerminalHelper.toHexWord(resp.getSW()) + ")");
        log.appendText(String.format(">> 00 %02X 00 00 (%s)\n<< \"%s\" | SW: %s\n\n",
                ins & 0xFF, label, msg, CardTerminalHelper.toHexWord(resp.getSW())));
    }

    private Node createBai3Tab() {
        TextField txtSquareSide = new TextField("6");
        txtSquareSide.setPrefWidth(80);
        TextField txtRectLength = new TextField("8");
        txtRectLength.setPrefWidth(80);
        TextField txtRectWidth = new TextField("5");
        txtRectWidth.setPrefWidth(80);

        Label lblRes = createBadge("Diện tích từ thẻ: (Chưa tính)", "#166534", "#dcfce7");
        TextArea log = createLogArea(11);

        Button btnSquare = createButton("⬛ Tính DT Hình vuông", "#2563eb");
        btnSquare.setOnAction(e -> {
            try {
                short side = Short.parseShort(txtSquareSide.getText().trim());
                byte[] data = ByteBuffer.allocate(2).putShort(side).array();
                CardTerminalHelper.selectApplet(simulator, AreaApplet.AID_HEX);
                ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, AreaApplet.INS_SQUARE, (byte) 0, (byte) 0, data);
                String sw = CardTerminalHelper.toHexWord(resp.getSW());
                if (resp.getSW() == 0x9000) {
                    String s = CardTerminalHelper.getResponseString(resp);
                    lblRes.setText(String.format("Diện tích Hình vuông (cạnh = %d) = %s (SW: %s)", side, s, sw));
                    log.appendText(String.format(">> 00 01 00 00 02 %s (Vuông cạnh %d)\n<< S = %s | SW: %s\n\n",
                            CardTerminalHelper.toHex(data), side, s, sw));
                } else {
                    lblRes.setText("Lỗi tính hình vuông (SW: " + sw + " - kiểm tra cạnh > 0 và <= 181)");
                    log.appendText(">> Tính hình vuông lỗi | SW: " + sw + "\n\n");
                }
            } catch (NumberFormatException ex) {
                log.appendText("❌ Vui lòng nhập cạnh hợp lệ!\n");
            }
        });

        Button btnRect = createButton("▭ Tính DT Hình chữ nhật", "#0d9488");
        btnRect.setOnAction(e -> {
            try {
                short len = Short.parseShort(txtRectLength.getText().trim());
                short wid = Short.parseShort(txtRectWidth.getText().trim());
                byte[] data = ByteBuffer.allocate(4).putShort(len).putShort(wid).array();
                CardTerminalHelper.selectApplet(simulator, AreaApplet.AID_HEX);
                ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, AreaApplet.INS_RECTANGLE, (byte) 0, (byte) 0, data);
                String sw = CardTerminalHelper.toHexWord(resp.getSW());
                if (resp.getSW() == 0x9000) {
                    String s = CardTerminalHelper.getResponseString(resp);
                    lblRes.setText(String.format("Diện tích HCN (%d x %d) = %s (SW: %s)", len, wid, s, sw));
                    log.appendText(String.format(">> 00 02 00 00 04 %s (HCN %dx%d)\n<< S = %s | SW: %s\n\n",
                            CardTerminalHelper.toHex(data), len, wid, s, sw));
                } else {
                    lblRes.setText("Lỗi tính HCN (SW: " + sw + " - kiểm tra dài, rộng > 0 và không tràn short)");
                    log.appendText(">> Tính HCN lỗi | SW: " + sw + "\n\n");
                }
            } catch (NumberFormatException ex) {
                log.appendText("❌ Vui lòng nhập kích thước hợp lệ!\n");
            }
        });

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.add(new Label("Hình vuông — Cạnh (a):"), 0, 0);
        grid.add(txtSquareSide, 1, 0);
        grid.add(btnSquare, 2, 0);

        grid.add(new Label("Hình chữ nhật — Dài (a):"), 0, 1);
        grid.add(txtRectLength, 1, 1);
        grid.add(new Label("Rộng (b):"), 2, 1);
        grid.add(txtRectWidth, 3, 1);
        grid.add(btnRect, 4, 1);

        VBox box = new VBox(12, grid, lblRes, new Label("Nhật ký APDU Bài 3:"), log);
        box.setPadding(new Insets(18));
        return box;
    }

    private Node createBai4Tab() {
        TextField txtMsv = new TextField("CT070263");
        TextField txtHoTen = new TextField("HO DUC VINH");
        TextField txtNgaySinh = new TextField("07/01/2004");
        TextField txtQueQuan = new TextField("QUYNH ANH, NGHE AN");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.add(new Label("Mã SV:"), 0, 0);
        form.add(txtMsv, 1, 0);
        form.add(new Label("Họ tên:"), 2, 0);
        form.add(txtHoTen, 3, 0);
        form.add(new Label("Ngày sinh:"), 0, 1);
        form.add(txtNgaySinh, 1, 1);
        form.add(new Label("Quê quán:"), 2, 1);
        form.add(txtQueQuan, 3, 1);

        Label lblRes = createBadge("Kết quả đọc từ thẻ: (Chưa gửi chuỗi)", "#1e40af", "#dbeafe");
        TextArea log = createLogArea(10);

        Button btnSave = createButton("📥 Gửi chuỗi xuống thẻ (INS 0x10)", "#2563eb");
        btnSave.setOnAction(e -> {
            String full = String.format("%s#%s#%s#%s",
                    txtMsv.getText().trim(), txtHoTen.getText().trim(),
                    txtNgaySinh.getText().trim(), txtQueQuan.getText().trim());
            CardTerminalHelper.selectApplet(simulator, StudentStringLab1Applet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendStringCommand(
                    simulator, (byte) 0x00, StudentStringLab1Applet.INS_SET_DATA, (byte) 0, (byte) 0, full);
            lblRes.setText("Đã lưu chuỗi lên thẻ (SW: " + CardTerminalHelper.toHexWord(resp.getSW()) + ")");
            log.appendText(">> 00 10 00 00 [\"" + full + "\"]\n<< SW: " + CardTerminalHelper.toHexWord(resp.getSW()) + "\n\n");
        });

        Button btnAll = createButton("Cả chuỗi", "#0f766e");
        btnAll.setOnAction(e -> readStudentOption(StudentStringLab1Applet.OPT_ALL, "Cả chuỗi", lblRes, log));
        Button btnMsv = createButton("Mã SV", "#475569");
        btnMsv.setOnAction(e -> readStudentOption(StudentStringLab1Applet.OPT_MSV, "Mã SV", lblRes, log));
        Button btnName = createButton("Họ tên", "#475569");
        btnName.setOnAction(e -> readStudentOption(StudentStringLab1Applet.OPT_NAME, "Họ tên", lblRes, log));
        Button btnDob = createButton("Ngày sinh", "#475569");
        btnDob.setOnAction(e -> readStudentOption(StudentStringLab1Applet.OPT_DOB, "Ngày sinh", lblRes, log));
        Button btnHome = createButton("Quê quán", "#475569");
        btnHome.setOnAction(e -> readStudentOption(StudentStringLab1Applet.OPT_HOMETOWN, "Quê quán", lblRes, log));

        HBox rowRead = new HBox(8, btnSave, btnAll, btnMsv, btnName, btnDob, btnHome);
        VBox box = new VBox(12, form, rowRead, lblRes, new Label("Nhật ký APDU Bài 4:"), log);
        box.setPadding(new Insets(18));
        return box;
    }

    private void readStudentOption(byte option, String label, Label lblRes, TextArea log) {
        CardTerminalHelper.selectApplet(simulator, StudentStringLab1Applet.AID_HEX);
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, StudentStringLab1Applet.INS_GET_DATA, option, (byte) 0);
        String sw = CardTerminalHelper.toHexWord(resp.getSW());
        if (resp.getSW() == 0x9000) {
            String val = CardTerminalHelper.getResponseString(resp);
            lblRes.setText(label + ": " + val + " (SW: " + sw + ")");
            log.appendText(String.format(">> 00 20 %02X 00 (%s)\n<< \"%s\" | SW: %s\n\n", option & 0xFF, label, val, sw));
        } else {
            lblRes.setText("Lỗi đọc " + label + " (SW: " + sw + " - hãy gửi chuỗi trước!)");
            log.appendText(String.format(">> 00 20 %02X 00 (%s)\n<< Lỗi SW: %s\n\n", option & 0xFF, label, sw));
        }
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
                "-fx-background-color: %s; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 12; -fx-cursor: hand;",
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
