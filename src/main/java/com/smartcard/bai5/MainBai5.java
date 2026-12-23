package com.smartcard.bai5;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;

import javax.smartcardio.ResponseAPDU;
import java.util.Scanner;

/**
 * Runner Console chạy kiểm thử Bài 5: Gửi chuỗi thông tin xuống và in tách các trường
 */
public class MainBai5 {

    public static void main(String[] args) {
        System.out.println("=== CHẠY KIỂM THỬ BÀI 5: GỬI CHUỖI TỔNG HỢP VÀ IN TÁCH ===");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, StudentStringApplet.AID_HEX, StudentStringApplet.class);
        boolean selected = CardTerminalHelper.selectApplet(simulator, StudentStringApplet.AID_HEX);

        if (!selected) {
            System.err.println("Lỗi: Không thể chọn Applet Bài 5 với AID: " + StudentStringApplet.AID_HEX);
            return;
        }
        System.out.println("Đã SELECT Applet AID: " + StudentStringApplet.AID_HEX + "\n");

        String studentInfo = "B21DCCN001#NGUYEN VAN A#01/01/2003#HA NOI";

        System.out.println("(Gợi ý: Bạn có thể nhập chuỗi định dạng: MSV#HoTen#NgaySinh#QueQuan)");
        System.out.println("Nhấn Enter để dùng chuỗi mặc định: " + studentInfo);
        Scanner scanner = new Scanner(System.in);
        System.out.print("Nhập chuỗi: ");
        if (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();
            if (!line.isEmpty()) {
                studentInfo = line;
            }
        }

        // 1. Gửi chuỗi tổng hợp xuống thẻ (INS 0x10)
        System.out.println("\n[1] Gửi chuỗi xuống thẻ: '" + studentInfo + "'");
        ResponseAPDU respSet = CardTerminalHelper.sendStringCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_SET_DATA, (byte) 0, (byte) 0, studentInfo);
        System.out.println("  -> SW: " + CardTerminalHelper.toHexWord(respSet.getSW()));

        // 2. Yêu cầu thẻ in cả chuỗi (P1 = 0x00)
        System.out.println("\n--- KẾT QUẢ ĐỌC TỪ THẺ ---");
        ResponseAPDU respAll = CardTerminalHelper.sendCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_GET_DATA, StudentStringApplet.OPT_ALL, (byte) 0);
        System.out.println("[In cả chuỗi]         : " + CardTerminalHelper.getResponseString(respAll));

        // 3. Yêu cầu thẻ in riêng lẻ từng trường (P1 = 0x01, 0x02, 0x03, 0x04)
        ResponseAPDU respMsv = CardTerminalHelper.sendCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_GET_DATA, StudentStringApplet.OPT_MSV, (byte) 0);
        System.out.println("[In riêng Mã SV]      : " + CardTerminalHelper.getResponseString(respMsv));

        ResponseAPDU respName = CardTerminalHelper.sendCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_GET_DATA, StudentStringApplet.OPT_NAME, (byte) 0);
        System.out.println("[In riêng Họ tên]     : " + CardTerminalHelper.getResponseString(respName));

        ResponseAPDU respDob = CardTerminalHelper.sendCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_GET_DATA, StudentStringApplet.OPT_DOB, (byte) 0);
        System.out.println("[In riêng Ngày sinh]  : " + CardTerminalHelper.getResponseString(respDob));

        ResponseAPDU respHome = CardTerminalHelper.sendCommand(simulator, StudentStringApplet.CLA_DEFAULT, StudentStringApplet.INS_GET_DATA, StudentStringApplet.OPT_HOMETOWN, (byte) 0);
        System.out.println("[In riêng Quê quán]   : " + CardTerminalHelper.getResponseString(respHome));
    }
}
