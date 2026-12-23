package com.smartcard.hello;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.licel.jcardsim.utils.AIDUtil;
import javacard.framework.AID;

import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;
import java.nio.charset.StandardCharsets;

/**
 * Chương trình giả lập đầu đọc thẻ (Host/Terminal) dùng jCardSim
 * để cài đặt, chọn Applet và gửi lệnh APDU lấy chuỗi "Hello World!".
 */
public class Main {

    private static final String APPLET_AID_HEX = "F000000001";

    public static void main(String[] args) {
        // 1. Khởi tạo bộ giả lập thẻ thông minh (jCardSim)
        CardSimulator simulator = new CardSimulator();

        // 2. Tạo AID (Application Identifier) và cài đặt HelloWorldApplet lên thẻ ảo
        AID appletAID = AIDUtil.create(APPLET_AID_HEX);
        simulator.installApplet(appletAID, HelloWorldApplet.class);

        // 3. Chọn (SELECT) Applet để bắt đầu giao tiếp
        boolean selected = simulator.selectApplet(appletAID);
        if (!selected) {
            System.err.println("Failed to select applet with AID: " + APPLET_AID_HEX);
            return;
        }
        System.out.println("Selected Applet (AID) : " + APPLET_AID_HEX);

        // 4. Tạo Command APDU: CLA=0x00, INS=0x01 (INS_SAY_HELLO), P1=0x00, P2=0x00
        CommandAPDU command = new CommandAPDU(0x00, 0x01, 0x00, 0x00);
        System.out.println("Command APDU (Hex)    : " + toHex(command.getBytes()));

        // 5. Gửi lệnh tới thẻ ảo và nhận Response APDU
        ResponseAPDU response = simulator.transmitCommand(command);

        System.out.println("Response SW (Status)  : " + String.format("%04X", response.getSW()));
        System.out.println("Response Data (Hex)   : " + toHex(response.getData()));

        // 6. Chuyển mảng byte nhận được thành chuỗi và in ra màn hình
        String message = new String(response.getData(), StandardCharsets.US_ASCII);
        System.out.println("Card Message          : " + message);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(String.format("%02X", bytes[i]));
        }
        return sb.toString();
    }
}
