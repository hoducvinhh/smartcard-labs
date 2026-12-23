package com.smartcard.bai3;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;

import javax.smartcardio.ResponseAPDU;
import java.util.Scanner;

/**
 * Runner Console chạy kiểm thử Bài 3: Máy tính bỏ túi (Cộng, Trừ, Nhân, Chia)
 */
public class MainBai3 {

    public static void main(String[] args) {
        System.out.println("=== CHẠY KIỂM THỬ BÀI 3: MÁY TÍNH BỎ TÚI ===");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, CalculatorApplet.AID_HEX, CalculatorApplet.class);
        boolean selected = CardTerminalHelper.selectApplet(simulator, CalculatorApplet.AID_HEX);

        if (!selected) {
            System.err.println("Lỗi: Không thể chọn Applet Bài 3 với AID: " + CalculatorApplet.AID_HEX);
            return;
        }
        System.out.println("Đã SELECT Applet AID: " + CalculatorApplet.AID_HEX + "\n");

        // 1. Chạy các ca kiểm thử mẫu tự động
        testCalculation(simulator, 1, '+', 1);
        testCalculation(simulator, 15, '-', 8);
        testCalculation(simulator, 6, '*', 7);
        testCalculation(simulator, 20, '/', 4);
        testCalculation(simulator, 10, '/', 0); // Ca chia cho 0

        // 2. Chế độ nhập biểu thức từ bàn phím (nếu có tương tác Console)
        System.out.println("\n--- BẠN CÓ THỂ THỬ NHẬP BIỂU THỨC TỪ BÀN PHÍM (Ví dụ: 1+1, 25*4) ---");
        System.out.println("(Nhấn Enter để bỏ qua nếu không nhập trực tiếp)");
        Scanner scanner = new Scanner(System.in);
        System.out.print("Nhập biểu thức (hoặc gõ 'exit' để dừng): ");
        if (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();
            if (!line.isEmpty() && !line.equalsIgnoreCase("exit")) {
                parseAndCalculate(simulator, line);
            }
        }
    }

    public static void testCalculation(CardSimulator simulator, int a, char op, int b) {
        String result = calculate(simulator, a, op, b);
        System.out.println(String.format("Phép tính: %d %c %d  ==>  %s", a, op, b, result));
    }

    /**
     * Gửi lệnh APDU tính toán xuống thẻ và nhận kết quả.
     */
    public static String calculate(CardSimulator simulator, int a, char op, int b) {
        byte ins;
        switch (op) {
            case '+':
                ins = CalculatorApplet.INS_ADD;
                break;
            case '-':
                ins = CalculatorApplet.INS_SUB;
                break;
            case '*':
            case 'x':
            case 'X':
                ins = CalculatorApplet.INS_MUL;
                break;
            case '/':
            case ':':
                ins = CalculatorApplet.INS_DIV;
                break;
            default:
                return "Lỗi: Toán tử không hợp lệ (chỉ hỗ trợ +, -, *, /)";
        }

        byte p1 = (byte) (a & 0xFF);
        byte p2 = (byte) (b & 0xFF);
        ResponseAPDU response = CardTerminalHelper.sendCommand(simulator, CalculatorApplet.CLA_DEFAULT, ins, p1, p2);

        if (response.getSW() == 0x9000) {
            return "Kết quả từ thẻ = " + CardTerminalHelper.getResponseString(response) + " (SW: 9000)";
        } else if (response.getSW() == 0x6A80) {
            return "Lỗi từ thẻ: Không thể chia cho 0! (SW: 6A80 - SW_WRONG_DATA)";
        } else {
            return "Lỗi thẻ: Mã SW = " + CardTerminalHelper.toHexWord(response.getSW());
        }
    }

    /**
     * Tách chuỗi biểu thức ví dụ "1+1" thành a=1, op='+', b=1 rồi tính toán.
     */
    public static void parseAndCalculate(CardSimulator simulator, String expr) {
        expr = expr.replaceAll("\\s+", "");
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
            System.out.println("Không nhận diện được toán tử (+, -, *, /) trong: " + expr);
            return;
        }

        try {
            int a = Integer.parseInt(expr.substring(0, opIdx));
            int b = Integer.parseInt(expr.substring(opIdx + 1));
            String result = calculate(simulator, a, op, b);
            System.out.println("-> " + result);
        } catch (NumberFormatException e) {
            System.out.println("Lỗi: Số không hợp lệ trong biểu thức.");
        }
    }
}
