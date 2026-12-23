package com.smartcard.lab4.vidu;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.licel.jcardsim.utils.AIDUtil;
import com.smartcard.common.CardTerminalHelper;
import javacard.framework.AID;

import javax.smartcardio.ResponseAPDU;
import java.nio.charset.StandardCharsets;

/**
 * Tiện ích đóng gói tham số cài đặt chuẩn Java Card 2.1.2+ và Runner kiểm thử Ví dụ 4.4.
 */
public class MainLab4Example {

    /**
     * Đóng gói mảng byte tham số install chuẩn:
     * [Li][AID][Lc (0x00)][La][Applet Data]
     */
    public static byte[] buildInstallParams(byte[] aidBytes, byte[] appData) {
        int aidLen = (aidBytes == null) ? 0 : aidBytes.length;
        int dataLen = (appData == null) ? 0 : appData.length;

        // 1 (Li) + aidLen + 1 (Lc=0) + 1 (La) + dataLen
        byte[] params = new byte[1 + aidLen + 1 + 1 + dataLen];
        int idx = 0;

        params[idx++] = (byte) aidLen;
        if (aidLen > 0) {
            System.arraycopy(aidBytes, 0, params, idx, aidLen);
            idx += aidLen;
        }

        params[idx++] = 0x00; // Lc = 0 (không có control info)
        params[idx++] = (byte) dataLen;
        if (dataLen > 0) {
            System.arraycopy(appData, 0, params, idx, dataLen);
        }
        return params;
    }

    public static byte[] hexToBytes(String hex) {
        String clean = hex.replaceAll("\\s+", "");
        byte[] out = new byte[clean.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(clean.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    public static void main(String[] args) {
        System.out.println("==================================================================");
        System.out.println("   KIỂM THỬ LAB 4 - VÍ DỤ 4.4: XỬ LÝ THAM SỐ CÀI ĐẶT INSTALL()    ");
        System.out.println("==================================================================\n");

        // 1. Chuẩn bị tham số cài đặt mặc định theo đề bài:
        // AID = "DIEM_THI", ID = "SV01", Số môn thi = 9 (0x09)
        byte[] aidBytes = hexToBytes(InstallParamExampleApplet.AID_HEX);
        byte[] appData = new byte[] { 'S', 'V', '0', '1', 0x09 };
        byte[] installParams = buildInstallParams(aidBytes, appData);

        System.out.println("Tham số cài đặt bArray truyền vào install():");
        System.out.println("  -> Hex: " + CardTerminalHelper.toHex(installParams));

        // 2. Khởi tạo Simulator và cài đặt Applet kèm tham số
        CardSimulator simulator = new CardSimulator();
        AID aid = AIDUtil.create(InstallParamExampleApplet.AID_HEX);
        simulator.installApplet(aid, InstallParamExampleApplet.class, installParams, (short) 0, (byte) installParams.length);
        simulator.selectApplet(aid);

        System.out.println("\n>> /select " + InstallParamExampleApplet.AID_HEX);
        System.out.println("<< 90 00");

        // 3. Gửi lệnh 00 00 01 02 để đọc ID sinh viên và số lượng môn thi
        System.out.println("\n>> /send 00000102");
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, InstallParamExampleApplet.INS_GET_INFO, (byte) 0x01, (byte) 0x02);
        byte[] data = resp.getData();
        System.out.println("<< " + CardTerminalHelper.toHex(data) + " " + CardTerminalHelper.toHexWord(resp.getSW()));

        if (data.length == 5) {
            String svId = new String(data, 0, 4, StandardCharsets.US_ASCII);
            int soMon = data[4] & 0xFF;
            System.out.println(String.format("==> Giải mã: ID sinh viên = '%s' | Số môn thi = %d", svId, soMon));
        }

        // 4. Kiểm thử thêm với tham số tùy biến: SV02, 5 môn thi
        System.out.println("\n--- THỬ NGHIỆM CÁ NHÂN HÓA KHÁC: ID='SV02', Số môn = 5 ---");
        byte[] customData = new byte[] { 'S', 'V', '0', '2', 0x05 };
        byte[] customParams = buildInstallParams(aidBytes, customData);
        CardSimulator sim2 = new CardSimulator();
        sim2.installApplet(aid, InstallParamExampleApplet.class, customParams, (short) 0, (byte) customParams.length);
        sim2.selectApplet(aid);

        ResponseAPDU resp2 = CardTerminalHelper.sendCommand(
                sim2, (byte) 0x00, InstallParamExampleApplet.INS_GET_INFO, (byte) 0x01, (byte) 0x02);
        byte[] data2 = resp2.getData();
        System.out.println("<< " + CardTerminalHelper.toHex(data2) + " " + CardTerminalHelper.toHexWord(resp2.getSW())
                + String.format(" (ID='%s', Số môn=%d)", new String(data2, 0, 4, StandardCharsets.US_ASCII), data2[4] & 0xFF));
    }
}
