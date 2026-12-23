package com.smartcard.bai4;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;

import javax.smartcardio.ResponseAPDU;
import java.util.Scanner;

/**
 * Runner Console chạy kiểm thử Bài 4: Nhập thông tin từ bàn phím và in theo 3 Case
 */
public class MainBai4 {

    public static void main(String[] args) {
        System.out.println("=== CHẠY KIỂM THỬ BÀI 4: NHẬP THÔNG TIN VÀ IN THEO 3 CASE ===");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, StudentInputApplet.AID_HEX, StudentInputApplet.class);
        boolean selected = CardTerminalHelper.selectApplet(simulator, StudentInputApplet.AID_HEX);

        if (!selected) {
            System.err.println("Lỗi: Không thể chọn Applet Bài 4 với AID: " + StudentInputApplet.AID_HEX);
            return;
        }
        System.out.println("Đã SELECT Applet AID: " + StudentInputApplet.AID_HEX + "\n");

        String inputName = "TRAN THI MAI";
        String inputDob  = "15/08/2003";

        // Cho phép nhập trực tiếp từ bàn phím nếu muốn
        System.out.println("(Gợi ý: Bạn có thể nhập từ bàn phím, hoặc nhấn Enter để dùng dữ liệu mặc định)");
        Scanner scanner = new Scanner(System.in);
        System.out.print("Nhập Họ tên sinh viên (mặc định: " + inputName + "): ");
        if (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();
            if (!line.isEmpty()) {
                inputName = line;
            }
        }

        System.out.print("Nhập Ngày sinh (mặc định: " + inputDob + "): ");
        if (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();
            if (!line.isEmpty()) {
                inputDob = line;
            }
        }

        // 1. Gửi lệnh nhập riêng lẻ Họ tên (INS 0x10)
        System.out.println("\n[1] Gửi Họ tên xuống thẻ: '" + inputName + "'");
        ResponseAPDU respSet1 = CardTerminalHelper.sendStringCommand(simulator, StudentInputApplet.CLA_DEFAULT, StudentInputApplet.INS_SET_NAME, (byte) 0, (byte) 0, inputName);
        System.out.println("  -> SW: " + CardTerminalHelper.toHexWord(respSet1.getSW()));

        // 2. Gửi lệnh nhập riêng lẻ Ngày sinh (INS 0x11)
        System.out.println("[2] Gửi Ngày sinh xuống thẻ: '" + inputDob + "'");
        ResponseAPDU respSet2 = CardTerminalHelper.sendStringCommand(simulator, StudentInputApplet.CLA_DEFAULT, StudentInputApplet.INS_SET_DOB, (byte) 0, (byte) 0, inputDob);
        System.out.println("  -> SW: " + CardTerminalHelper.toHexWord(respSet2.getSW()));

        // 3. Đọc lại và in theo 3 Case theo yêu cầu đề bài
        System.out.println("\n--- KẾT QUẢ ĐỌC TỪ THẺ THEO 3 CASE ---");

        // Case 1: In họ tên
        ResponseAPDU respCase1 = CardTerminalHelper.sendCommand(simulator, StudentInputApplet.CLA_DEFAULT, StudentInputApplet.INS_GET_INFO, StudentInputApplet.CASE_NAME, (byte) 0);
        System.out.println("Case 1 (In họ tên)             : " + CardTerminalHelper.getResponseString(respCase1));

        // Case 2: In ngày sinh
        ResponseAPDU respCase2 = CardTerminalHelper.sendCommand(simulator, StudentInputApplet.CLA_DEFAULT, StudentInputApplet.INS_GET_INFO, StudentInputApplet.CASE_DOB, (byte) 0);
        System.out.println("Case 2 (In ngày sinh)          : " + CardTerminalHelper.getResponseString(respCase2));

        // Case 3: In cả họ tên và ngày sinh
        ResponseAPDU respCase3 = CardTerminalHelper.sendCommand(simulator, StudentInputApplet.CLA_DEFAULT, StudentInputApplet.INS_GET_INFO, StudentInputApplet.CASE_ALL, (byte) 0);
        System.out.println("Case 3 (In cả họ tên & ngày sinh): " + CardTerminalHelper.getResponseString(respCase3));
    }
}
