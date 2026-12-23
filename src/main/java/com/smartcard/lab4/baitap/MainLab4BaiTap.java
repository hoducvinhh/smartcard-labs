package com.smartcard.lab4.baitap;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.licel.jcardsim.utils.AIDUtil;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.lab4.vidu.MainLab4Example;
import javacard.framework.AID;

import javax.smartcardio.ResponseAPDU;
import java.nio.charset.StandardCharsets;

/**
 * Runner Console kiểm thử Bài thực hành 4 - Bài tập mục 4.5:
 * Quản lý điểm thi sinh viên (Nhập, In, Sửa, Xóa điểm) kèm kiểm chứng các ràng buộc:
 * - Tự động in toàn bộ điểm sau mỗi lần Nhập / Sửa / Xóa.
 * - Không cho phép trùng ID môn học (SW: 6A80).
 * - Không cho phép nhập vượt quá số môn thi đã cài đặt (SW: 6A84).
 */
public class MainLab4BaiTap {

    public static void main(String[] args) {
        System.out.println("=========================================================================");
        System.out.println("     KIỂM THỬ LAB 4 - BÀI TẬP 4.5: APPLET LƯU ĐIỂM THI SINH VIÊN        ");
        System.out.println("=========================================================================\n");

        // 1. Cài đặt Applet với tham số chuẩn theo đề bài: AID = DIEM_THI, ID = SV01, Số môn = 9
        byte[] aidBytes = MainLab4Example.hexToBytes(StudentGradeApplet.AID_HEX);
        byte[] appData = new byte[] { 'S', 'V', '0', '1', 0x09 };
        byte[] installParams = MainLab4Example.buildInstallParams(aidBytes, appData);

        CardSimulator simulator = new CardSimulator();
        AID aid = AIDUtil.create(StudentGradeApplet.AID_HEX);
        simulator.installApplet(aid, StudentGradeApplet.class, installParams, (short) 0, (byte) installParams.length);
        simulator.selectApplet(aid);

        // Kiểm tra thông tin cài đặt từ install()
        ResponseAPDU infoResp = CardTerminalHelper.sendCommand(
                simulator, StudentGradeApplet.CLA_DEFAULT, StudentGradeApplet.INS_GET_INFO, (byte) 0, (byte) 0);
        byte[] info = infoResp.getData();
        System.out.println(String.format("Thông tin khởi tạo từ install(): AID=%s | ID='%s' | Số môn tối đa=%d\n",
                StudentGradeApplet.AID_HEX, new String(info, 0, 4, StandardCharsets.US_ASCII), info[4] & 0xFF));

        // 2. Nhập điểm theo đúng ví dụ đề bài: [01, 08], [02, 06], [04, 09]
        System.out.println("--- BƯỚC 1: NHẬP ĐIỂM (Tự động in điểm sau mỗi lần nhập) ---");
        nhapDiem(simulator, 0x01, 8);
        nhapDiem(simulator, 0x02, 6);
        nhapDiem(simulator, 0x04, 9);

        // 3. Thử nhập trùng ID môn học (ID = 0x02) -> Mong đợi báo lỗi 6A80
        System.out.println("\n--- BƯỚC 2: THỬ NHẬP TRÙNG ID MÔN (Môn 0x02) ---");
        nhapDiem(simulator, 0x02, 10);

        // 4. Sửa điểm môn 0x02 thành 10 -> Tự động in danh sách điểm sau khi sửa
        System.out.println("\n--- BƯỚC 3: SỬA ĐIỂM MÔN 0x02 THÀNH 10 ---");
        suaDiem(simulator, 0x02, 10);

        // 5. Xóa điểm môn 0x01 -> Tự động in danh sách điểm sau khi xóa
        System.out.println("\n--- BƯỚC 4: XÓA ĐIỂM MÔN 0x01 ---");
        xoaDiem(simulator, 0x01);

        // 6. Gọi lệnh In điểm độc lập (INS = 0x02)
        System.out.println("\n--- BƯỚC 5: GỌI LỆNH IN ĐIỂM ĐỘC LẬP (INS 0x02) ---");
        ResponseAPDU inResp = CardTerminalHelper.sendCommand(
                simulator, StudentGradeApplet.CLA_DEFAULT, StudentGradeApplet.INS_IN_DIEM, (byte) 0, (byte) 0);
        printGrades("In toàn bộ điểm", inResp);

        // 7. Thử nhập đầy 9 môn và vượt quá số môn (môn thứ 10 -> lỗi 6A84)
        System.out.println("\n--- BƯỚC 6: KIỂM THỬ VƯỢT QUÁ SỐ MÔN THI TỐI ĐA (9 MÔN) ---");
        for (int mon = 10; mon <= 17; mon++) {
            nhapDiem(simulator, mon, 7);
        }
    }

    private static void nhapDiem(CardSimulator sim, int monId, int diem) {
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                sim, StudentGradeApplet.CLA_DEFAULT, StudentGradeApplet.INS_NHAP_DIEM, (byte) monId, (byte) diem);
        printGrades(String.format("Nhập [Môn 0x%02X, Điểm %d]", monId, diem), resp);
    }

    private static void suaDiem(CardSimulator sim, int monId, int diemMoi) {
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                sim, StudentGradeApplet.CLA_DEFAULT, StudentGradeApplet.INS_SUA_DIEM, (byte) monId, (byte) diemMoi);
        printGrades(String.format("Sửa  [Môn 0x%02X -> Điểm %d]", monId, diemMoi), resp);
    }

    private static void xoaDiem(CardSimulator sim, int monId) {
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                sim, StudentGradeApplet.CLA_DEFAULT, StudentGradeApplet.INS_XOA_DIEM, (byte) monId, (byte) 0);
        printGrades(String.format("Xóa  [Môn 0x%02X]", monId), resp);
    }

    public static void printGrades(String action, ResponseAPDU resp) {
        int sw = resp.getSW();
        if (sw == 0x9000) {
            byte[] data = resp.getData();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i + 1 < data.length; i += 2) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(String.format("[Môn 0x%02X: %d]", data[i] & 0xFF, data[i + 1] & 0xFF));
            }
            System.out.println(String.format("%-28s -> SW: 9000 | Hex: %s | Danh sách: %s",
                    action, CardTerminalHelper.toHex(data), (sb.length() == 0 ? "(Trống)" : sb.toString())));
        } else if (sw == 0x6A80) {
            System.out.println(String.format("%-28s -> LỖI SW: 6A80 (Trùng ID môn học!)", action));
        } else if (sw == 0x6A84) {
            System.out.println(String.format("%-28s -> LỖI SW: 6A84 (Đã đủ số môn thi tối đa!)", action));
        } else if (sw == 0x6A83) {
            System.out.println(String.format("%-28s -> LỖI SW: 6A83 (Không tìm thấy ID môn học!)", action));
        } else {
            System.out.println(String.format("%-28s -> LỖI SW: %s", action, CardTerminalHelper.toHexWord(sw)));
        }
    }
}
