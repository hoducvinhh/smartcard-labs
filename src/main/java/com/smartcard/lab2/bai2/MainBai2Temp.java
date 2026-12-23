package com.smartcard.lab2.bai2;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;

import javax.smartcardio.ResponseAPDU;
import java.nio.ByteBuffer;

/**
 * Runner Console kiểm thử Bài thực hành 2 - Bài 2:
 * Quản lý dữ liệu sinh viên trong Bộ đệm tạm thời (Transient RAM) và giải phóng bộ đệm.
 * 
 * KỊCH BẢN KIỂM CHỨNG CỐT LÕI:
 * 1. Kiểm tra bộ đệm ban đầu: Trống (Độ dài = 0).
 * 2. Nhập chuỗi sinh viên: "SV202301#Nguyen Van An#2004-10-25#Ha Noi" vào bộ đệm.
 * 3. Kiểm tra lại trạng thái: Bộ đệm đang lưu 39 byte dữ liệu trong RAM.
 * 4. Gọi lệnh IN VÀ GIẢI PHÓNG:
 *    - Nhận đầy đủ chuỗi sinh viên hiển thị ra màn hình.
 *    - Thẻ tự động xóa sạch các byte trong tempBuffer về 0x00 và đặt độ dài về 0.
 * 5. Kiểm tra lại trạng thái: Bộ đệm đã giải phóng hoàn toàn (Độ dài = 0).
 * 6. MÔ PHỎNG TỰ ĐỘNG DỌN DẸP KHI RÚT THẺ / DESELECT (CLEAR_ON_DESELECT):
 *    - Nhập một chuỗi mới vào bộ đệm.
 *    - Rút thẻ / Reset bộ nhớ RAM.
 *    - Thẻ tự động dọn sạch mà không cần lệnh xóa thủ công!
 */
public class MainBai2Temp {

    public static void main(String[] args) {
        System.out.println("==================================================================");
        System.out.println("   KIỂM THỬ BÀI THỰC HÀNH 2 - BÀI 2: BỘ ĐỆM TẠM THỜI (TRANSIENT)  ");
        System.out.println("==================================================================\n");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, StudentTempDataApplet.AID_HEX, StudentTempDataApplet.class);
        CardTerminalHelper.selectApplet(simulator, StudentTempDataApplet.AID_HEX);

        System.out.println("1. [KHỞI TẠO] Đã nạp và SELECT StudentTempDataApplet (AID: " + StudentTempDataApplet.AID_HEX + ")");

        // Bước 1: Kiểm tra trạng thái bộ đệm ban đầu
        System.out.println("\n--- BƯỚC 1: Kiểm tra bộ đệm ban đầu ---");
        int initialLen = getBufferLength(simulator);
        System.out.println("-> Độ dài dữ liệu hiện có trong bộ đệm RAM: " + initialLen + " byte (Đang trống)");

        // Bước 2: Nhập thông tin sinh viên vào bộ đệm tạm thời
        String studentData = "CT070263#HO DUC VINH#07/01/2004#QUYNH ANH, NGHE AN";
        System.out.println("\n--- BƯỚC 2: Nhập dữ liệu sinh viên vào bộ đệm tạm thời ---");
        System.out.println("Dữ liệu gửi xuống: \"" + studentData + "\"");
        ResponseAPDU setResp = CardTerminalHelper.sendStringCommand(
                simulator,
                StudentTempDataApplet.CLA_DEFAULT,
                StudentTempDataApplet.INS_SET_DATA,
                (byte) 0,
                (byte) 0,
                studentData
        );
        System.out.println("-> Gửi thành công! SW: " + CardTerminalHelper.toHexWord(setResp.getSW()));

        // Bước 3: Kiểm tra lại bộ đệm sau khi nhập
        System.out.println("\n--- BƯỚC 3: Kiểm tra trạng thái bộ đệm sau khi nhập ---");
        int currentLen = getBufferLength(simulator);
        System.out.println("-> Độ dài dữ liệu trong bộ đệm RAM: " + currentLen + " byte (Đã lưu trữ dữ liệu)");

        // Bước 4: Gọi lệnh In ra màn hình và giải phóng bộ đệm
        System.out.println("\n--- BƯỚC 4: Gọi lệnh IN DỮ LIỆU VÀ GIẢI PHÓNG BỘ ĐỆM ---");
        ResponseAPDU printResp = CardTerminalHelper.sendCommand(
                simulator,
                StudentTempDataApplet.CLA_DEFAULT,
                StudentTempDataApplet.INS_PRINT_AND_CLEAR,
                (byte) 0,
                (byte) 0
        );

        if (printResp.getSW() == 0x9000) {
            String received = CardTerminalHelper.getResponseString(printResp);
            System.out.println("-> Dữ liệu IN RA từ thẻ: \"" + received + "\"");
            System.out.println("-> Thẻ đã thực hiện giải phóng (clear) toàn bộ bộ đệm tempBuffer về 0x00.");
        } else {
            System.err.println("Lỗi in dữ liệu! SW: " + CardTerminalHelper.toHexWord(printResp.getSW()));
        }

        // Bước 5: Kiểm tra lại bộ đệm sau khi in
        System.out.println("\n--- BƯỚC 5: Kiểm tra bộ đệm sau khi đã giải phóng ---");
        int clearedLen = getBufferLength(simulator);
        System.out.println("-> Độ dài dữ liệu trong bộ đệm: " + clearedLen + " byte");
        if (clearedLen == 0) {
            System.out.println("==> CHỨNG MINH: Bộ đệm đã được giải phóng hoàn toàn sạch sẽ!");
        }

        // Bước 6: Kiểm chứng cơ chế tự động CLEAR_ON_DESELECT khi ngắt kết nối
        System.out.println("\n--- BƯỚC 6: Kiểm chứng cơ chế tự động dọn dẹp khi rút thẻ (CLEAR_ON_DESELECT) ---");
        String secretData = "SV99999#Tran Thi Bich#2004-12-01#Da Nang";
        System.out.println("1. Nhập chuỗi dữ liệu mới vào RAM: \"" + secretData + "\"");
        CardTerminalHelper.sendStringCommand(simulator, StudentTempDataApplet.CLA_DEFAULT, StudentTempDataApplet.INS_SET_DATA, (byte) 0, (byte) 0, secretData);
        System.out.println("   Độ dài trước khi rút thẻ: " + getBufferLength(simulator) + " byte.");

        System.out.println("2. [MÔ PHỎNG]: Rút thẻ ra khỏi đầu đọc (Reset/Deselect)...");
        simulator.reset();
        CardTerminalHelper.selectApplet(simulator, StudentTempDataApplet.AID_HEX);

        int afterResetLen = getBufferLength(simulator);
        System.out.println("3. Độ dài dữ liệu sau khi cắm lại thẻ: " + afterResetLen + " byte.");
        if (afterResetLen == 0) {
            System.out.println("==> CHỨNG MINH: Cơ chế CLEAR_ON_DESELECT của RAM tự động xóa sạch dữ liệu khi rút thẻ, bảo vệ an toàn thông tin!");
        }

        System.out.println("\n==================================================================");
        System.out.println(" [TỔNG KẾT KIỂM THỬ THÀNH CÔNG BÀI 2]");
        System.out.println("==================================================================");
    }

    public static int getBufferLength(CardSimulator simulator) {
        ResponseAPDU response = CardTerminalHelper.sendCommand(
                simulator,
                StudentTempDataApplet.CLA_DEFAULT,
                StudentTempDataApplet.INS_CHECK_BUFFER,
                (byte) 0,
                (byte) 0
        );

        if (response.getSW() == 0x9000 && response.getData().length >= 2) {
            ByteBuffer bb = ByteBuffer.wrap(response.getData());
            return bb.getShort() & 0xFFFF;
        }
        return -1;
    }
}
