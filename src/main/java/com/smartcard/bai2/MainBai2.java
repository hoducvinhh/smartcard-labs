package com.smartcard.bai2;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;

import javax.smartcardio.ResponseAPDU;

/**
 * Runner Console chạy kiểm thử Bài 2: Applet 3 chức năng fix sẵn
 */
public class MainBai2 {

    public static void main(String[] args) {
        System.out.println("=== CHẠY KIỂM THỬ BÀI 2: THÔNG TIN FIX SẴN TỪ ĐẦU ===");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, InfoFixedApplet.AID_HEX, InfoFixedApplet.class);
        boolean selected = CardTerminalHelper.selectApplet(simulator, InfoFixedApplet.AID_HEX);

        if (!selected) {
            System.err.println("Lỗi: Không thể chọn Applet Bài 2 với AID: " + InfoFixedApplet.AID_HEX);
            return;
        }
        System.out.println("Đã SELECT Applet AID: " + InfoFixedApplet.AID_HEX + "\n");

        // Chức năng 1: In ra họ tên (INS 0x01)
        ResponseAPDU resp1 = CardTerminalHelper.sendCommand(simulator, InfoFixedApplet.CLA_DEFAULT, InfoFixedApplet.INS_GET_NAME, (byte) 0, (byte) 0);
        System.out.println("[Chức năng 1] Lệnh: 00 01 00 00");
        System.out.println("  -> SW      : " + CardTerminalHelper.toHexWord(resp1.getSW()));
        System.out.println("  -> Họ tên  : " + CardTerminalHelper.getResponseString(resp1) + "\n");

        // Chức năng 2: In ra ngày sinh (INS 0x02)
        ResponseAPDU resp2 = CardTerminalHelper.sendCommand(simulator, InfoFixedApplet.CLA_DEFAULT, InfoFixedApplet.INS_GET_DOB, (byte) 0, (byte) 0);
        System.out.println("[Chức năng 2] Lệnh: 00 02 00 00");
        System.out.println("  -> SW      : " + CardTerminalHelper.toHexWord(resp2.getSW()));
        System.out.println("  -> Ngày sinh: " + CardTerminalHelper.getResponseString(resp2) + "\n");

        // Chức năng 3: In ra cả họ tên và ngày sinh (INS 0x03)
        ResponseAPDU resp3 = CardTerminalHelper.sendCommand(simulator, InfoFixedApplet.CLA_DEFAULT, InfoFixedApplet.INS_GET_ALL, (byte) 0, (byte) 0);
        System.out.println("[Chức năng 3] Lệnh: 00 03 00 00");
        System.out.println("  -> SW      : " + CardTerminalHelper.toHexWord(resp3.getSW()));
        System.out.println("  -> Kết quả : " + CardTerminalHelper.getResponseString(resp3));
    }
}
