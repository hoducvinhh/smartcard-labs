package com.smartcard.lab5;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.lab5.masterPack.MasterApp;
import com.smartcard.lab5.slavePack.SlaveApp;
import com.smartcard.lab5.slavePack.SlaveApp1;

import javax.smartcardio.ResponseAPDU;

/**
 * Runner Console kiểm thử trọn bộ BÀI THỰC HÀNH SỐ 5:
 * Chia sẻ đối tượng giữa các Applet thông qua Shareable Interface Object (SIO).
 */
public class MainLab5 {

    public static void main(String[] args) {
        System.out.println("==========================================================================");
        System.out.println("    KIỂM THỬ LAB 5: CHIA SẺ ĐỐI TƯỢNG GIỮA CÁC APPLET (SHAREABLE SIO)     ");
        System.out.println("==========================================================================\n");

        // 1. Khởi tạo thẻ ảo và cài đặt cả Applet Chủ (MasterApp) lẫn Applet Khách (SlaveApp, SlaveApp1)
        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, MasterApp.AID_HEX, MasterApp.class);
        CardTerminalHelper.installApplet(simulator, SlaveApp.AID_HEX, SlaveApp.class);
        CardTerminalHelper.installApplet(simulator, SlaveApp1.AID_HEX, SlaveApp1.class);

        System.out.println("Đã cài đặt 3 Applet lên thẻ:");
        System.out.println(" - MasterApp (Server): " + MasterApp.AID_HEX);
        System.out.println(" - SlaveApp  (Client): " + SlaveApp.AID_HEX);
        System.out.println(" - SlaveApp1 (Client): " + SlaveApp1.AID_HEX);

        // 2. Chọn SlaveApp (1122334455050101)
        CardTerminalHelper.selectApplet(simulator, SlaveApp.AID_HEX);
        System.out.println("\n>> /select " + SlaveApp.AID_HEX + " -> 9000");

        // Ca 1 (Mục 5.4): Chia sẻ mảng thông qua bộ đệm APDU toàn cục
        System.out.println("\n--- CA 1 (Mục 5.4): Lấy mảng từ MasterApp qua Global APDU buffer ---");
        ResponseAPDU r1 = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, SlaveApp.INS_GET_ARRAY_GLOBAL, (byte) 0x01, (byte) 0x02);
        printResponse("00 00 01 02", r1);

        // Ca 2 (Mục 5.5): Truyền mảng riêng của Slave -> Firewall chặn (6F00)
        System.out.println("\n--- CA 2 (Mục 5.5): Truyền mảng cục bộ của Slave -> Bị Applet Firewall chặn ---");
        ResponseAPDU r2 = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, SlaveApp.INS_GET_ARRAY_LOCAL_FAIL, (byte) 0x01, (byte) 0x02);
        printResponse("00 01 01 02", r2);

        // Ca 3 (Mục 5.5 - Kịch bản 1): Gọi tinhDiem(8, 9) với kiểu dữ liệu cơ bản byte
        System.out.println("\n--- CA 3 (Mục 5.5 - Kịch bản 1): sio.tinhDiem(Toán=8, Văn=9) kiểu cơ bản ---");
        ResponseAPDU r3 = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, SlaveApp.INS_TINH_DIEM_PRIMITIVE, (byte) 0x08, (byte) 0x09);
        printResponse("00 02 08 09", r3);

        // Ca 4: Truyền tham số parameter = 0x01 -> MasterApp từ chối cấp SIO
        System.out.println("\n--- CA 4 (Bảo mật SIO): Gửi parameter = 0x01 -> Master từ chối cấp SIO ---");
        ResponseAPDU r4 = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, SlaveApp.INS_TEST_BAD_PARAM, (byte) 0x01, (byte) 0x00);
        printResponse("00 03 01 00", r4);

        // 3. Chọn SlaveApp1 (1122334455050102) cho Kịch bản 2
        CardTerminalHelper.selectApplet(simulator, SlaveApp1.AID_HEX);
        System.out.println("\n>> /select " + SlaveApp1.AID_HEX + " -> 9000");

        System.out.println("\n--- CA 5 (Mục 5.5 - Kịch bản 2): Dùng trường public static của SinhVien ---");
        ResponseAPDU r5 = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, SlaveApp1.INS_TINH_DIEM_STATIC, (byte) 0x01, (byte) 0x02);
        printResponse("00 00 01 02", r5);

        System.out.println("\n--- CA 6 (Mục 5.5 - Kịch bản 2 Lỗi): Dùng trường non-static chưa hợp lệ ---");
        ResponseAPDU r6 = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, SlaveApp1.INS_TINH_DIEM_NON_STATIC_FAIL, (byte) 0x01, (byte) 0x02);
        printResponse("00 01 01 02", r6);
    }

    private static void printResponse(String cmdHex, ResponseAPDU resp) {
        String dataHex = CardTerminalHelper.toHex(resp.getData());
        String swHex = CardTerminalHelper.toHexWord(resp.getSW());
        System.out.println(">> /send " + cmdHex);
        System.out.println("<< " + (dataHex.isEmpty() ? swHex : dataHex + " " + swHex));
    }
}
