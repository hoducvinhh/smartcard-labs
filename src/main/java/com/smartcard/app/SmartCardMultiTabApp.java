package com.smartcard.app;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.bai1.HelloApplet;
import com.smartcard.bai2.InfoFixedApplet;
import com.smartcard.bai3.CalculatorApplet;
import com.smartcard.bai4.StudentInputApplet;
import com.smartcard.bai5.StudentStringApplet;
import com.smartcard.common.CardTerminalHelper;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import javax.smartcardio.ResponseAPDU;

/**
 * ỨNG DỤNG GIAO DIỆN CHÍNH: 5 Tab trên 1 màn hình JavaFX
 * Tương ứng trọn bộ 5 bài trong Bài thực hành số 1 - Tìm hiểu về APDU.
 */
public class SmartCardMultiTabApp extends Application {

    private CardSimulator simulator;

    @Override
    public void start(Stage stage) {
        // 1. Khởi tạo một chiếc thẻ thông minh ảo duy nhất
        simulator = new CardSimulator();

        // 2. Cài đặt cả 5 Applet lên cùng chiếc thẻ ảo này
        CardTerminalHelper.installApplet(simulator, HelloApplet.AID_HEX, HelloApplet.class);
        CardTerminalHelper.installApplet(simulator, InfoFixedApplet.AID_HEX, InfoFixedApplet.class);
        CardTerminalHelper.installApplet(simulator, CalculatorApplet.AID_HEX, CalculatorApplet.class);
        CardTerminalHelper.installApplet(simulator, StudentInputApplet.AID_HEX, StudentInputApplet.class);
        CardTerminalHelper.installApplet(simulator, StudentStringApplet.AID_HEX, StudentStringApplet.class);

        // 3. Xây dựng TabPane với 5 Tab
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab tab1 = new Tab("Bài 1: Hello", createTab1Content());
        Tab tab2 = new Tab("Bài 2: Fix sẵn", createTab2Content());
        Tab tab3 = new Tab("Bài 3: Máy tính", createTab3Content());
        Tab tab4 = new Tab("Bài 4: Nhập & In", createTab4Content());
        Tab tab5 = new Tab("Bài 5: Tách chuỗi", createTab5Content());

        tabPane.getTabs().addAll(tab1, tab2, tab3, tab4, tab5);

        // 4. Header tiêu đề chính
        Label headerTitle = new Label("BÀI THỰC HÀNH SỐ 1 – TÌM HIỂU VỀ APDU");
        headerTitle.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1a365d;");

        Label headerSub = new Label("Mô phỏng Thẻ thông minh Java Card trên jCardSim • Giao diện tương tác 5 bài");
        headerSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #4a5568;");

        VBox headerBox = new VBox(4, headerTitle, headerSub);
        headerBox.setPadding(new Insets(16, 20, 12, 20));
        headerBox.setStyle("-fx-background-color: #ebf8ff; -fx-border-color: #bee3f8; -fx-border-width: 0 0 1 0;");

        BorderPane root = new BorderPane();
        root.setTop(headerBox);
        root.setCenter(tabPane);
        root.setStyle("-fx-font-family: 'Segoe UI', Tahoma, sans-serif;");

        stage.setTitle("Java Card & APDU Simulator - Bài Thực Hành Số 1");
        stage.setScene(new Scene(root, 760, 560));
        stage.setMinWidth(700);
        stage.setMinHeight(520);
        stage.show();
    }

    // ==========================================
    // TAB 1: BÀI 1 - IN CHỮ "Hello"
    // ==========================================
    private Node createTab1Content() {
        Label desc = new Label("Bài 1: Tạo Applet in ra chữ 'Hello' (AID: " + HelloApplet.AID_HEX + ")");
        desc.setStyle("-fx-font-weight: bold; -fx-text-fill: #2b6cb0;");

        Button btnSend = new Button("Gửi APDU Hello (00 01 00 00)");
        btnSend.setStyle("-fx-background-color: #3182ce; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16;");

        ResultBox resultBox = new ResultBox();

        btnSend.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, HelloApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, HelloApplet.CLA_DEFAULT, HelloApplet.INS_SAY_HELLO, (byte) 0, (byte) 0);
            resultBox.update("00 01 00 00", resp, CardTerminalHelper.getResponseString(resp));
        });

        VBox content = new VBox(16, desc, btnSend, resultBox);
        content.setPadding(new Insets(20));
        return content;
    }

    // ==========================================
    // TAB 2: BÀI 2 - THÔNG TIN FIX SẴN
    // ==========================================
    private Node createTab2Content() {
        Label desc = new Label("Bài 2: Applet có 3 chức năng được fix sẵn từ đầu (AID: " + InfoFixedApplet.AID_HEX + ")");
        desc.setStyle("-fx-font-weight: bold; -fx-text-fill: #2b6cb0;");

        Button btnName = new Button("Chức năng 1: In Họ Tên");
        Button btnDob  = new Button("Chức năng 2: In Ngày Sinh");
        Button btnAll  = new Button("Chức năng 3: In Họ Tên & Ngày Sinh");

        String btnStyle = "-fx-background-color: #2b6cb0; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 14;";
        btnName.setStyle(btnStyle);
        btnDob.setStyle(btnStyle);
        btnAll.setStyle("-fx-background-color: #2c5282; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 14;");

        HBox btnBox = new HBox(10, btnName, btnDob, btnAll);

        ResultBox resultBox = new ResultBox();

        btnName.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, InfoFixedApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, InfoFixedApplet.CLA_DEFAULT, InfoFixedApplet.INS_GET_NAME, (byte) 0, (byte) 0);
            resultBox.update("00 01 00 00", resp, CardTerminalHelper.getResponseString(resp));
        });

        btnDob.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, InfoFixedApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, InfoFixedApplet.CLA_DEFAULT, InfoFixedApplet.INS_GET_DOB, (byte) 0, (byte) 0);
            resultBox.update("00 02 00 00", resp, CardTerminalHelper.getResponseString(resp));
        });

        btnAll.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, InfoFixedApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, InfoFixedApplet.CLA_DEFAULT, InfoFixedApplet.INS_GET_ALL, (byte) 0, (byte) 0);
            resultBox.update("00 03 00 00", resp, CardTerminalHelper.getResponseString(resp));
        });

        VBox content = new VBox(16, desc, btnBox, resultBox);
        content.setPadding(new Insets(20));
        return content;
    }

    // ==========================================
    // TAB 3: BÀI 3 - MÁY TÍNH BỎ TÚI (CALCULATOR)
    // ==========================================
    private Node createTab3Content() {
        Label desc = new Label("Bài 3: Applet máy tính bỏ túi (+, -, *, /) (AID: " + CalculatorApplet.AID_HEX + ")");
        desc.setStyle("-fx-font-weight: bold; -fx-text-fill: #2b6cb0;");

        TextField txtExpr = new TextField("1+1");
        txtExpr.setPromptText("Gõ biểu thức, ví dụ: 1+1, 25*4, 100/5");
        txtExpr.setPrefWidth(220);

        Button btnCalc = new Button("Tính toán (Gửi APDU)");
        btnCalc.setStyle("-fx-background-color: #38a169; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16;");

        HBox inputBox = new HBox(12, new Label("Biểu thức:"), txtExpr, btnCalc);
        inputBox.setAlignment(Pos.CENTER_LEFT);

        Label guideLabel = new Label("Gợi ý: Bạn có thể nhập bất kỳ phép toán nào từ bàn phím (+, -, *, /) hoặc thử chia cho 0 để kiểm tra mã lỗi 6A80!");
        guideLabel.setStyle("-fx-font-style: italic; -fx-text-fill: #718096;");

        ResultBox resultBox = new ResultBox();

        btnCalc.setOnAction(e -> {
            String expr = txtExpr.getText().replaceAll("\\s+", "");
            if (expr.isEmpty()) return;

            char op = 0;
            int opIdx = -1;
            for (int i = 0; i < expr.length(); i++) {
                char c = expr.charAt(i);
                if ((c == '+' || c == '-' || c == '*' || c == '/') && i > 0) {
                    op = c;
                    opIdx = i;
                    break;
                }
            }

            if (opIdx == -1) {
                resultBox.setError("Biểu thức không hợp lệ. Vui lòng nhập dạng 'a+b', 'a*b', v.v.");
                return;
            }

            try {
                int a = Integer.parseInt(expr.substring(0, opIdx));
                int b = Integer.parseInt(expr.substring(opIdx + 1));

                byte ins;
                switch (op) {
                    case '+': ins = CalculatorApplet.INS_ADD; break;
                    case '-': ins = CalculatorApplet.INS_SUB; break;
                    case '*': ins = CalculatorApplet.INS_MUL; break;
                    case '/': ins = CalculatorApplet.INS_DIV; break;
                    default: return;
                }

                CardTerminalHelper.selectApplet(simulator, CalculatorApplet.AID_HEX);
                String cmdHex = String.format("00 %02X %02X %02X", ins, a & 0xFF, b & 0xFF);
                ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, CalculatorApplet.CLA_DEFAULT, ins, (byte) a, (byte) b);

                if (resp.getSW() == 0x9000) {
                    String val = CardTerminalHelper.getResponseString(resp);
                    resultBox.update(cmdHex, resp, String.format("%d %c %d = %s", a, op, b, val));
                } else if (resp.getSW() == 0x6A80) {
                    resultBox.update(cmdHex, resp, "Lỗi từ thẻ: Không thể chia cho 0! (SW 6A80)");
                } else {
                    resultBox.update(cmdHex, resp, "Lỗi từ thẻ: Mã trạng thái " + CardTerminalHelper.toHexWord(resp.getSW()));
                }
            } catch (NumberFormatException ex) {
                resultBox.setError("Vui lòng chỉ nhập các số nguyên hợp lệ.");
            }
        });

        VBox content = new VBox(14, desc, inputBox, guideLabel, resultBox);
        content.setPadding(new Insets(20));
        return content;
    }

    // ==========================================
    // TAB 4: BÀI 4 - NHẬP TỪ BÀN PHÍM VÀ IN RA
    // ==========================================
    private Node createTab4Content() {
        Label desc = new Label("Bài 4: Nhập họ tên, ngày sinh từ bàn phím và in theo 3 Case (AID: " + StudentInputApplet.AID_HEX + ")");
        desc.setStyle("-fx-font-weight: bold; -fx-text-fill: #2b6cb0;");

        TextField txtName = new TextField("TRAN THI MAI");
        TextField txtDob  = new TextField("15/08/2003");
        txtName.setPrefWidth(220);
        txtDob.setPrefWidth(220);

        Button btnSetName = new Button("Gửi Họ Tên (INS 10)");
        Button btnSetDob  = new Button("Gửi Ngày Sinh (INS 11)");
        btnSetName.setStyle("-fx-background-color: #4a5568; -fx-text-fill: white; -fx-font-weight: bold;");
        btnSetDob.setStyle("-fx-background-color: #4a5568; -fx-text-fill: white; -fx-font-weight: bold;");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.addRow(0, new Label("Họ tên sinh viên:"), txtName, btnSetName);
        grid.addRow(1, new Label("Ngày sinh:"), txtDob, btnSetDob);

        Label readLabel = new Label("Yêu cầu đọc lại từ thẻ (theo 3 Case đề bài):");
        readLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2d3748;");

        Button btnCase1 = new Button("Case 1: In Họ Tên");
        Button btnCase2 = new Button("Case 2: In Ngày Sinh");
        Button btnCase3 = new Button("Case 3: In Cả Hai");

        String caseStyle = "-fx-background-color: #319795; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 14;";
        btnCase1.setStyle(caseStyle);
        btnCase2.setStyle(caseStyle);
        btnCase3.setStyle("-fx-background-color: #285e61; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 14;");

        HBox caseBox = new HBox(10, btnCase1, btnCase2, btnCase3);

        ResultBox resultBox = new ResultBox();

        btnSetName.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, StudentInputApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendStringCommand(simulator, StudentInputApplet.CLA_DEFAULT, StudentInputApplet.INS_SET_NAME, (byte) 0, (byte) 0, txtName.getText().trim());
            resultBox.update("00 10 00 00 [Data]", resp, "Đã lưu Họ tên xuống thẻ thành công.");
        });

        btnSetDob.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, StudentInputApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendStringCommand(simulator, StudentInputApplet.CLA_DEFAULT, StudentInputApplet.INS_SET_DOB, (byte) 0, (byte) 0, txtDob.getText().trim());
            resultBox.update("00 11 00 00 [Data]", resp, "Đã lưu Ngày sinh xuống thẻ thành công.");
        });

        btnCase1.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, StudentInputApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, StudentInputApplet.CLA_DEFAULT, StudentInputApplet.INS_GET_INFO, StudentInputApplet.CASE_NAME, (byte) 0);
            resultBox.update("00 20 01 00", resp, CardTerminalHelper.getResponseString(resp));
        });

        btnCase2.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, StudentInputApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, StudentInputApplet.CLA_DEFAULT, StudentInputApplet.INS_GET_INFO, StudentInputApplet.CASE_DOB, (byte) 0);
            resultBox.update("00 20 02 00", resp, CardTerminalHelper.getResponseString(resp));
        });

        btnCase3.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, StudentInputApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, StudentInputApplet.CLA_DEFAULT, StudentInputApplet.INS_GET_INFO, StudentInputApplet.CASE_ALL, (byte) 0);
            resultBox.update("00 20 03 00", resp, CardTerminalHelper.getResponseString(resp));
        });

        VBox content = new VBox(14, desc, grid, readLabel, caseBox, resultBox);
        content.setPadding(new Insets(20));
        return content;
    }

    // ==========================================
    // TAB 5: BÀI 5 - GỬI CHUỖI TỔNG HỢP VÀ IN TÁCH
    // ==========================================
    private Node createTab5Content() {
        Label desc = new Label("Bài 5: Nhập một chuỗi (MSV#HoTen#NgaySinh#QueQuan) và in tách / in cả chuỗi (AID: " + StudentStringApplet.AID_HEX + ")");
        desc.setStyle("-fx-font-weight: bold; -fx-text-fill: #2b6cb0;");

        TextField txtMsv = new TextField("B21DCCN001");
        TextField txtName = new TextField("NGUYEN VAN A");
        TextField txtDob = new TextField("01/01/2003");
        TextField txtHome = new TextField("HA NOI");

        GridPane inputGrid = new GridPane();
        inputGrid.setHgap(10);
        inputGrid.setVgap(6);
        inputGrid.addRow(0, new Label("Mã sinh viên:"), txtMsv, new Label("Họ và tên:"), txtName);
        inputGrid.addRow(1, new Label("Ngày sinh:"), txtDob, new Label("Quê quán:"), txtHome);

        Button btnSendString = new Button("Gói & Gửi chuỗi xuống thẻ (INS 10)");
        btnSendString.setStyle("-fx-background-color: #805ad5; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16;");

        Label readLabel = new Label("Chức năng đọc từ thẻ:");
        readLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2d3748;");

        Button btnAll = new Button("In Cả Chuỗi");
        Button btnMsv = new Button("In Riêng Mã SV");
        Button btnName = new Button("In Riêng Họ Tên");
        Button btnDob = new Button("In Riêng Ngày Sinh");
        Button btnHome = new Button("In Riêng Quê Quán");

        String getBtnStyle = "-fx-background-color: #6b46c1; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 7 12;";
        btnAll.setStyle("-fx-background-color: #553c9a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 7 12;");
        btnMsv.setStyle(getBtnStyle);
        btnName.setStyle(getBtnStyle);
        btnDob.setStyle(getBtnStyle);
        btnHome.setStyle(getBtnStyle);

        HBox readBox = new HBox(8, btnAll, btnMsv, btnName, btnDob, btnHome);

        ResultBox resultBox = new ResultBox();

        btnSendString.setOnAction(e -> {
            String combined = String.format("%s#%s#%s#%s",
                    txtMsv.getText().trim(),
                    txtName.getText().trim(),
                    txtDob.getText().trim(),
                    txtHome.getText().trim());

            CardTerminalHelper.selectApplet(simulator, StudentStringApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendStringCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_SET_DATA, (byte) 0, (byte) 0, combined);
            resultBox.update("00 10 00 00 [Chuỗi #" + combined + "]", resp, "Đã gửi chuỗi tổng hợp và thẻ đã tách các trường xong.");
        });

        btnAll.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, StudentStringApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_GET_DATA, StudentStringApplet.OPT_ALL, (byte) 0);
            resultBox.update("00 20 00 00 (P1=00)", resp, CardTerminalHelper.getResponseString(resp));
        });

        btnMsv.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, StudentStringApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_GET_DATA, StudentStringApplet.OPT_MSV, (byte) 0);
            resultBox.update("00 20 01 00 (P1=01)", resp, CardTerminalHelper.getResponseString(resp));
        });

        btnName.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, StudentStringApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_GET_DATA, StudentStringApplet.OPT_NAME, (byte) 0);
            resultBox.update("00 20 02 00 (P1=02)", resp, CardTerminalHelper.getResponseString(resp));
        });

        btnDob.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, StudentStringApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_GET_DATA, StudentStringApplet.OPT_DOB, (byte) 0);
            resultBox.update("00 20 03 00 (P1=03)", resp, CardTerminalHelper.getResponseString(resp));
        });

        btnHome.setOnAction(e -> {
            CardTerminalHelper.selectApplet(simulator, StudentStringApplet.AID_HEX);
            ResponseAPDU resp = CardTerminalHelper.sendCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_GET_DATA, StudentStringApplet.OPT_HOMETOWN, (byte) 0);
            resultBox.update("00 20 04 00 (P1=04)", resp, CardTerminalHelper.getResponseString(resp));
        });

        VBox content = new VBox(14, desc, inputGrid, btnSendString, readLabel, readBox, resultBox);
        content.setPadding(new Insets(20));
        return content;
    }

    // ==========================================
    // KHU VỰC HIỂN THỊ LOG APDU & KẾT QUẢ DÙNG CHUNG
    // ==========================================
    private static class ResultBox extends VBox {
        private Label lblCmd;
        private Label lblSw;
        private Label lblDataHex;
        private Label lblResult;

        public ResultBox() {
            super(8);
            setPadding(new Insets(14));
            setStyle("-fx-background-color: #f7fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-background-radius: 8;");

            lblCmd     = new Label("-");
            lblSw      = new Label("-");
            lblDataHex = new Label("-");
            lblResult  = new Label("-");

            lblResult.setStyle("-fx-font-weight: bold; -fx-text-fill: #2b6cb0; -fx-font-size: 14px;");

            getChildren().addAll(
                createRow("Lệnh Command APDU:", lblCmd),
                createRow("Status Word (SW)   :", lblSw),
                createRow("Response Data (Hex):", lblDataHex),
                createRow("Kết quả từ thẻ     :", lblResult)
            );
        }

        private HBox createRow(String title, Label val) {
            Label t = new Label(title);
            t.setPrefWidth(160);
            t.setStyle("-fx-font-weight: bold; -fx-text-fill: #4a5568;");
            HBox row = new HBox(8, t, val);
            row.setAlignment(Pos.CENTER_LEFT);
            return row;
        }

        public void update(String cmd, ResponseAPDU resp, String resultText) {
            lblCmd.setText(cmd);
            int sw = resp.getSW();
            lblSw.setText(String.format("%04X (%s)", sw, sw == 0x9000 ? "SUCCESS" : "ERROR"));
            lblDataHex.setText(CardTerminalHelper.toHex(resp.getData()));
            lblResult.setText(resultText);
        }

        public void setError(String msg) {
            lblCmd.setText("-");
            lblSw.setText("ERROR");
            lblDataHex.setText("-");
            lblResult.setText(msg);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
