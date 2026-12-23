package com.smartcard.common;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.licel.jcardsim.utils.AIDUtil;
import javacard.framework.AID;
import javacard.framework.Applet;

import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;
import java.nio.charset.StandardCharsets;

/**
 * Lớp tiện ích dùng chung cho các bài thực hành Java Card & APDU:
 * - Khởi tạo và cài đặt Applet lên thẻ ảo jCardSim
 * - Đóng gói và gửi nhận Command APDU / Response APDU
 * - Định dạng chuỗi Hex và giải mã văn bản ASCII
 */
public class CardTerminalHelper {

    /**
     * Cài đặt một Applet lên thẻ ảo với AID chỉ định.
     */
    public static AID installApplet(CardSimulator simulator, String aidHex, Class<? extends Applet> appletClass) {
        AID aid = AIDUtil.create(aidHex);
        simulator.installApplet(aid, appletClass);
        return aid;
    }

    /**
     * Chọn (SELECT) Applet đang hoạt động trên thẻ ảo.
     */
    public static boolean selectApplet(CardSimulator simulator, String aidHex) {
        AID aid = AIDUtil.create(aidHex);
        return simulator.selectApplet(aid);
    }

    /**
     * Gửi Command APDU không có dữ liệu (Case 1 hoặc Case 2).
     */
    public static ResponseAPDU sendCommand(CardSimulator simulator, byte cla, byte ins, byte p1, byte p2) {
        CommandAPDU command = new CommandAPDU(cla & 0xFF, ins & 0xFF, p1 & 0xFF, p2 & 0xFF);
        return simulator.transmitCommand(command);
    }

    /**
     * Gửi Command APDU có dữ liệu gửi kèm (Case 3 hoặc Case 4).
     */
    public static ResponseAPDU sendCommand(CardSimulator simulator, byte cla, byte ins, byte p1, byte p2, byte[] data) {
        CommandAPDU command = new CommandAPDU(cla & 0xFF, ins & 0xFF, p1 & 0xFF, p2 & 0xFF, data);
        return simulator.transmitCommand(command);
    }

    /**
     * Gửi chuỗi văn bản ASCII kèm trong Command APDU.
     */
    public static ResponseAPDU sendStringCommand(CardSimulator simulator, byte cla, byte ins, byte p1, byte p2, String text) {
        byte[] data = text.getBytes(StandardCharsets.US_ASCII);
        return sendCommand(simulator, cla, ins, p1, p2, data);
    }

    /**
     * Đọc chuỗi văn bản từ Response APDU (giải mã ASCII).
     */
    public static String getResponseString(ResponseAPDU response) {
        byte[] data = response.getData();
        if (data == null || data.length == 0) {
            return "";
        }
        return new String(data, StandardCharsets.US_ASCII);
    }

    /**
     * Chuyển mảng byte sang chuỗi Hex cách nhau bởi dấu cách (ví dụ: "48 65 6C 6C 6F").
     */
    public static String toHex(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(String.format("%02X", bytes[i]));
        }
        return sb.toString();
    }

    /**
     * Chuyển một giá trị short/int thành chuỗi Hex 4 ký tự (ví dụ: "9000", "6A80").
     */
    public static String toHexWord(int value) {
        return String.format("%04X", value & 0xFFFF);
    }
}
