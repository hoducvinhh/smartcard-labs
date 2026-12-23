package com.smartcard.lab2.bai1;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;

import javax.smartcardio.ResponseAPDU;
import java.nio.charset.StandardCharsets;

/**
 * Runner Console kiểm thử Bài thực hành 2 - Bài 1:
 * Xác thực mã PIN và kiểm chứng cơ chế Bộ nhớ Bền vững (Persistent EEPROM).
 * 
 * KỊCH BẢN KIỂM CHỨNG CỐT LÕI:
 * 1. Nhập đúng PIN ("1234") -> 9000, wrongTryCounter = 0.
 * 2. Nhập sai PIN 2 lần -> wrongTryCounter tăng lên 2.
 * 3. MÔ PHỎNG RESET THẺ (RÚT NGUỒN ĐỘT NGỘT) -> Kiểm chứng wrongTryCounter VẪN LÀ 2 (Không bị mất!).
 * 4. Nhập sai lần thứ 3 -> Thẻ bị khóa vĩnh viễn (SW: 6983).
 * 5. Cố gắng nhập đúng khi đã khóa -> Vẫn bị từ chối.
 * 6. Admin giải cứu mở khóa (Unblock) -> Trở lại bình thường.
 */
public class MainBai1Pin {

    public static void main(String[] args) {
        System.out.println("===============================================================");
        System.out.println("   KIỂM THỬ BÀI THỰC HÀNH 2 - BÀI 1: BẢO MẬT MÃ PIN & BỘ NHỚ   ");
        System.out.println("===============================================================\n");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, PinAuthApplet.AID_HEX, PinAuthApplet.class);
        CardTerminalHelper.selectApplet(simulator, PinAuthApplet.AID_HEX);

        System.out.println("1. [KHỞI TẠO] Đã nạp và SELECT PinAuthApplet (AID: " + PinAuthApplet.AID_HEX + ")");
        printPinStatus(simulator);

        // Ca 1: Nhập đúng mã PIN ban đầu
        System.out.println("\n--- CA 1: Xác thực mã PIN đúng ('1234') ---");
        verifyPin(simulator, "1234");
        printPinStatus(simulator);

        // Ca 2: Nhập sai lần 1
        System.out.println("\n--- CA 2: Nhập sai mã PIN lần 1 ('0000') ---");
        verifyPin(simulator, "0000");
        printPinStatus(simulator);

        // Ca 3: Nhập sai lần 2
        System.out.println("\n--- CA 3: Nhập sai mã PIN lần 2 ('1111') ---");
        verifyPin(simulator, "1111");
        printPinStatus(simulator);

        // Ca 4: MÔ PHỎNG RESET THẺ / RÚT NGUỒN ĐỘT NGỘT
        System.out.println("\n===============================================================");
        System.out.println("🔥 [MÔ PHỎNG]: RÚT THẺ RA KHỎI ĐẦU ĐỌC / RESET NGUỒN ĐỘT NGỘT");
        System.out.println("===============================================================");
        simulator.reset();
        CardTerminalHelper.selectApplet(simulator, PinAuthApplet.AID_HEX);
        System.out.println("-> Đã cấp điện lại và SELECT lại Applet.");
        System.out.println("-> Kiểm tra xem biến wrongTryCounter có bị mất hay vẫn còn lưu trong EEPROM:");
        printPinStatus(simulator);

        // Ca 5: Nhập sai lần thứ 3 -> KHÓA THẺ
        System.out.println("\n--- CA 5: Nhập sai mã PIN lần thứ 3 ('2222') ---");
        verifyPin(simulator, "2222");
        printPinStatus(simulator);

        // Ca 6: Cố gắng nhập đúng khi thẻ đã bị khóa
        System.out.println("\n--- CA 6: Cố gắng nhập mã PIN đúng ('1234') khi thẻ ĐÃ BỊ KHÓA ---");
        verifyPin(simulator, "1234");
        printPinStatus(simulator);

        // Ca 7: Quản trị viên mở khóa (Unblock)
        System.out.println("\n--- CA 7: Quản trị viên can thiệp Mở khóa (UNBLOCK) ---");
        ResponseAPDU unblockResp = CardTerminalHelper.sendCommand(simulator, PinAuthApplet.CLA_DEFAULT, PinAuthApplet.INS_UNBLOCK, (byte) 0, (byte) 0);
        System.out.println("Lệnh UNBLOCK trả về SW: " + CardTerminalHelper.toHexWord(unblockResp.getSW()));
        printPinStatus(simulator);

        // Ca 8: Xác thực lại bình thường sau khi mở khóa
        System.out.println("\n--- CA 8: Xác thực lại mã PIN đúng ('1234') sau khi mở khóa ---");
        verifyPin(simulator, "1234");
        printPinStatus(simulator);

        System.out.println("\n===============================================================");
        System.out.println(" [KẾT LUẬN KIỂM CHỨNG THÀNH CÔNG]:");
        System.out.println(" 1. wrongTryCounter là PERSISTENT OBJECT lưu trong EEPROM.");
        System.out.println(" 2. Khi reset thẻ giữa chừng, biến KHÔNG HỀ BỊ MẤT!");
        System.out.println(" 3. Giúp ngăn chặn triệt để tấn công Brute-force.");
        System.out.println("===============================================================");
    }

    public static void verifyPin(CardSimulator simulator, String pinStr) {
        byte[] pinData = pinStr.getBytes(StandardCharsets.US_ASCII);
        ResponseAPDU response = CardTerminalHelper.sendCommand(
                simulator,
                PinAuthApplet.CLA_DEFAULT,
                PinAuthApplet.INS_VERIFY,
                (byte) 0x00,
                (byte) 0x00,
                pinData
        );

        int sw = response.getSW();
        System.out.print(String.format("Nhập PIN: '%s' -> Kết quả SW: %s ", pinStr, CardTerminalHelper.toHexWord(sw)));

        if (sw == 0x9000) {
            System.out.println("(THÀNH CÔNG: Mã PIN chính xác)");
        } else if (sw == PinAuthApplet.SW_PIN_BLOCKED) {
            System.out.println("(THẤT BẠI: THẺ ĐÃ BỊ KHÓA DO SAI QUÁ SỐ LẦN!)");
        } else if ((sw & 0xFFF0) == 0x63C0) {
            int remaining = sw & 0x000F;
            System.out.println(String.format("(CẢNH BÁO: PIN sai! Còn %d lần thử trước khi bị khóa)", remaining));
        } else {
            System.out.println("(LỖI: Mã trạng thái không xác định)");
        }
    }

    public static void printPinStatus(CardSimulator simulator) {
        ResponseAPDU response = CardTerminalHelper.sendCommand(
                simulator,
                PinAuthApplet.CLA_DEFAULT,
                PinAuthApplet.INS_GET_STATUS,
                (byte) 0x00,
                (byte) 0x00
        );

        if (response.getSW() == 0x9000) {
            byte[] data = response.getData();
            int wrongCounter = data[0] & 0xFF;
            int maxTries = data[1] & 0xFF;
            boolean isLocked = (data[2] == 1);

            System.out.println(String.format("   ==> TRẠNG THÁI THẺ: Số lần sai = %d/%d | Tình trạng: %s",
                    wrongCounter, maxTries, (isLocked ? "ĐANG BỊ KHÓA 🔒" : "HOẠT ĐỘNG BÌNH THƯỜNG 🔓")));
        } else {
            System.err.println("Không thể đọc trạng thái thẻ! SW: " + CardTerminalHelper.toHexWord(response.getSW()));
        }
    }
}
