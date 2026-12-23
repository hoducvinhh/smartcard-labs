package com.smartcard.bai1;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;

import javax.smartcardio.ResponseAPDU;

/**
 * Runner Console chạy kiểm thử Bài 1: In chữ "Hello"
 */
public class MainBai1 {

    public static void main(String[] args) {
        System.out.println("=== CHẠY KIỂM THỬ BÀI 1: IN CHỮ 'Hello' ===");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, HelloApplet.AID_HEX, HelloApplet.class);
        boolean selected = CardTerminalHelper.selectApplet(simulator, HelloApplet.AID_HEX);

        if (!selected) {
            System.err.println("Lỗi: Không thể chọn Applet Bài 1 với AID: " + HelloApplet.AID_HEX);
            return;
        }
        System.out.println("1. Đã SELECT Applet AID: " + HelloApplet.AID_HEX);

        // Gửi Command APDU: 00 01 00 00
        System.out.println("2. Gửi Command APDU: 00 01 00 00");
        ResponseAPDU response = CardTerminalHelper.sendCommand(simulator, HelloApplet.CLA_DEFAULT, HelloApplet.INS_SAY_HELLO, (byte) 0x00, (byte) 0x00);

        System.out.println("3. Response SW      : " + CardTerminalHelper.toHexWord(response.getSW()));
        System.out.println("4. Response Data Hex: " + CardTerminalHelper.toHex(response.getData()));
        System.out.println("5. Kết quả từ thẻ   : " + CardTerminalHelper.getResponseString(response));
    }
}
