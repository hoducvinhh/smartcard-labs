package com.smartcard.dieukien2026;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.licel.jcardsim.utils.AIDUtil;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.dieukien2026.bai1.EmployeeEchoApplet;
import com.smartcard.dieukien2026.bai2.EmployeeTempBufferApplet;
import com.smartcard.dieukien2026.bai3.EmpCardApplet;
import com.smartcard.dieukien2026.bai4.ClientSalaryApplet;
import com.smartcard.dieukien2026.bai4.ServerAttendanceApplet;
import com.smartcard.dieukien2026.bai5.PinRsaSignApplet;
import com.smartcard.lab4.vidu.MainLab4Example;
import javacard.framework.AID;

import javax.smartcardio.ResponseAPDU;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.RSAPublicKeySpec;
import java.util.Arrays;

/**
 * Runner Console kiểm thử trọn bộ BÀI ĐIỀU KIỆN SMART CARD 2026-2027 (Bài 1 -> Bài 5).
 */
public class MainDieuKien2026 {

    private static final String EMP_STRING = "CT070263#HO DUC VINH#CNTT#01/09/2026";

    public static void main(String[] args) throws Exception {
        System.out.println("===========================================================================");
        System.out.println("      KIỂM THỬ BÀI ĐIỀU KIỆN SMART CARD 2026-2027 (CT070263 - HO DUC VINH) ");
        System.out.println("===========================================================================\n");

        CardSimulator simulator = new CardSimulator();

        // Cài đặt các Applet Bài 1, 2, 3, 4, 5
        CardTerminalHelper.installApplet(simulator, EmployeeEchoApplet.AID_HEX, EmployeeEchoApplet.class);
        CardTerminalHelper.installApplet(simulator, EmployeeTempBufferApplet.AID_HEX, EmployeeTempBufferApplet.class);

        byte[] empCardAidBytes = MainLab4Example.hexToBytes(EmpCardApplet.AID_HEX);
        byte[] empIdBytes = "CT070263".getBytes(StandardCharsets.US_ASCII);
        byte[] empInstallParams = MainLab4Example.buildInstallParams(empCardAidBytes, empIdBytes);
        AID empCardAid = AIDUtil.create(EmpCardApplet.AID_HEX);
        simulator.installApplet(empCardAid, EmpCardApplet.class, empInstallParams, (short) 0, (byte) empInstallParams.length);

        CardTerminalHelper.installApplet(simulator, ServerAttendanceApplet.AID_HEX, ServerAttendanceApplet.class);
        CardTerminalHelper.installApplet(simulator, ClientSalaryApplet.AID_HEX, ClientSalaryApplet.class);
        CardTerminalHelper.installApplet(simulator, PinRsaSignApplet.AID_HEX, PinRsaSignApplet.class);

        // ---------------------------------------------------------------------
        // BÀI 1: Echo chuỗi nhân viên và Host tách in riêng lẻ từng thông tin
        // ---------------------------------------------------------------------
        System.out.println("=== BÀI 1: ECHO CHUỖI NHÂN VIÊN & IN RIÊNG LẺ TRÊN HOST ===");
        CardTerminalHelper.selectApplet(simulator, EmployeeEchoApplet.AID_HEX);
        ResponseAPDU r1 = CardTerminalHelper.sendStringCommand(
                simulator, (byte) 0x00, EmployeeEchoApplet.INS_ECHO_INFO, (byte) 0, (byte) 0, EMP_STRING);
        String echoed = CardTerminalHelper.getResponseString(r1);
        System.out.println("Thẻ trả về (SW " + CardTerminalHelper.toHexWord(r1.getSW()) + "): " + echoed);
        String[] parts = echoed.split("#");
        if (parts.length == 4) {
            System.out.println("  + Mã nhân viên : " + parts[0]);
            System.out.println("  + Họ tên NV    : " + parts[1]);
            System.out.println("  + Phòng ban    : " + parts[2]);
            System.out.println("  + Ngày vào làm : " + parts[3]);
        }

        // ---------------------------------------------------------------------
        // BÀI 2: Lưu vào tempBuffer (Transient RAM), in ra và giải phóng
        // ---------------------------------------------------------------------
        System.out.println("\n=== BÀI 2: BỘ ĐỆM TẠM THỜI (TRANSIENT RAM) & GIẢI PHÓNG ===");
        CardTerminalHelper.selectApplet(simulator, EmployeeTempBufferApplet.AID_HEX);
        CardTerminalHelper.sendStringCommand(
                simulator, (byte) 0x00, EmployeeTempBufferApplet.INS_SET_DATA, (byte) 0, (byte) 0, EMP_STRING);
        System.out.println("Sau khi gửi -> Độ dài tempBuffer = " + checkTempLen(simulator) + " byte");
        ResponseAPDU r2Print = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, EmployeeTempBufferApplet.INS_PRINT_AND_CLEAR, (byte) 0, (byte) 0);
        System.out.println("In từ tempBuffer: " + CardTerminalHelper.getResponseString(r2Print)
                + " (SW: " + CardTerminalHelper.toHexWord(r2Print.getSW()) + ")");
        System.out.println("Sau khi giải phóng -> Độ dài tempBuffer = " + checkTempLen(simulator) + " byte");

        // ---------------------------------------------------------------------
        // BÀI 3: EMPCARD01 với Menu 4 Case
        // ---------------------------------------------------------------------
        System.out.println("\n=== BÀI 3: EMPCARD01 (AID: " + EmpCardApplet.AID_HEX + ") & MENU 4 CASE ===");
        simulator.selectApplet(empCardAid);
        ResponseAPDU r3Default = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, EmpCardApplet.INS_GET_INFO, EmpCardApplet.CASE_MA_NV, (byte) 0);
        System.out.println("Case 1 (mặc định từ install): " + CardTerminalHelper.getResponseString(r3Default));
        CardTerminalHelper.sendStringCommand(
                simulator, (byte) 0x00, EmpCardApplet.INS_SET_INFO, (byte) 0, (byte) 0, EMP_STRING);
        System.out.println("Case 1 (Mã NV)    : " + readEmpCase(simulator, EmpCardApplet.CASE_MA_NV));
        System.out.println("Case 2 (Họ tên)   : " + readEmpCase(simulator, EmpCardApplet.CASE_HO_TEN));
        System.out.println("Case 3 (Phòng ban): " + readEmpCase(simulator, EmpCardApplet.CASE_PHONG_BAN));
        System.out.println("Case 4 (Toàn bộ)  : " + readEmpCase(simulator, EmpCardApplet.CASE_ALL));

        // ---------------------------------------------------------------------
        // BÀI 4: SIO xemLuong(byte maNV) qua P1
        // ---------------------------------------------------------------------
        System.out.println("\n=== BÀI 4: SIO XEM LƯƠNG QUA P1 ===");
        CardTerminalHelper.selectApplet(simulator, ClientSalaryApplet.AID_HEX);
        ResponseAPDU r4Ok = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, ClientSalaryApplet.INS_XEM_LUONG, (byte) 0x63, (byte) 0x00);
        System.out.println("Tra cứu maNV = 0x63 (CT070263): Lương = " + (r4Ok.getData()[0] & 0xFF)
                + " triệu (SW: " + CardTerminalHelper.toHexWord(r4Ok.getSW()) + ")");
        ResponseAPDU r4Err = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, ClientSalaryApplet.INS_XEM_LUONG, (byte) 0x7F, (byte) 0x00);
        System.out.println("Tra cứu maNV = 0x7F (không tồn tại): SW = " + CardTerminalHelper.toHexWord(r4Err.getSW()));

        // ---------------------------------------------------------------------
        // BÀI 5: PIN (sai 3 lần khóa) + Ký RSA trên thẻ + Host Verify
        // ---------------------------------------------------------------------
        System.out.println("\n=== BÀI 5: XÁC THỰC PIN + KÝ RSA + HOST VERIFY BẰNG PUBLIC KEY ===");
        CardTerminalHelper.selectApplet(simulator, PinRsaSignApplet.AID_HEX);

        // Thử ký khi chưa xác thực PIN -> 6982
        byte[] msgToSign = EMP_STRING.getBytes(StandardCharsets.US_ASCII);
        ResponseAPDU r5NoPin = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, PinRsaSignApplet.INS_SIGN_DATA, (byte) 0, (byte) 0, msgToSign);
        System.out.println("1. Ký khi chưa nhập PIN -> SW: " + CardTerminalHelper.toHexWord(r5NoPin.getSW()));

        // Thử sai PIN 1 lần -> 63C2
        ResponseAPDU r5Wrong1 = CardTerminalHelper.sendStringCommand(
                simulator, (byte) 0x00, PinRsaSignApplet.INS_VERIFY_PIN, (byte) 0, (byte) 0, "0000");
        System.out.println("2. Nhập sai PIN ('0000') -> SW: " + CardTerminalHelper.toHexWord(r5Wrong1.getSW()) + " (Còn 2 lần)");

        // Nhập đúng PIN "1234" -> 9000
        ResponseAPDU r5OkPin = CardTerminalHelper.sendStringCommand(
                simulator, (byte) 0x00, PinRsaSignApplet.INS_VERIFY_PIN, (byte) 0, (byte) 0, "1234");
        System.out.println("3. Nhập đúng PIN ('1234') -> SW: " + CardTerminalHelper.toHexWord(r5OkPin.getSW()));

        // Ký số trên thẻ
        ResponseAPDU r5Sign = CardTerminalHelper.sendCommand(
                simulator, (byte) 0x00, PinRsaSignApplet.INS_SIGN_DATA, (byte) 0, (byte) 0, msgToSign);
        byte[] signatureBytes = r5Sign.getData();
        System.out.println("4. Thẻ ký RSA-1024 -> " + signatureBytes.length + " byte (SW: " + CardTerminalHelper.toHexWord(r5Sign.getSW()) + ")");

        // Host lấy Public Key từ thẻ và tự verify bằng java.security.Signature
        PublicKey hostPubKey = fetchPublicKeyFromCard(simulator);
        boolean verified = verifyOnHost(hostPubKey, msgToSign, signatureBytes);
        System.out.println("5. Host kiểm tra chữ ký bằng Public Key từ thẻ -> Kết quả: " + verified);

        // Kiểm chứng Reset thẻ không sinh lại cặp khóa RSA
        simulator.reset();
        CardTerminalHelper.selectApplet(simulator, PinRsaSignApplet.AID_HEX);
        PublicKey pubKeyAfterReset = fetchPublicKeyFromCard(simulator);
        System.out.println("6. Sau khi reset thẻ, Public Key có giữ nguyên không? -> "
                + Arrays.equals(hostPubKey.getEncoded(), pubKeyAfterReset.getEncoded()));

        // Kiểm chứng khóa thẻ sau 3 lần sai PIN
        for (int i = 1; i <= 3; i++) {
            ResponseAPDU rWrong = CardTerminalHelper.sendStringCommand(
                    simulator, (byte) 0x00, PinRsaSignApplet.INS_VERIFY_PIN, (byte) 0, (byte) 0, "9999");
            System.out.println("7." + i + " Nhập sai PIN lần " + i + " -> SW: " + CardTerminalHelper.toHexWord(rWrong.getSW()));
        }
    }

    private static int checkTempLen(CardSimulator sim) {
        ResponseAPDU r = CardTerminalHelper.sendCommand(
                sim, (byte) 0x00, EmployeeTempBufferApplet.INS_CHECK_BUFFER, (byte) 0, (byte) 0);
        return ByteBuffer.wrap(r.getData()).getShort() & 0xFFFF;
    }

    private static String readEmpCase(CardSimulator sim, byte menuCase) {
        ResponseAPDU r = CardTerminalHelper.sendCommand(
                sim, (byte) 0x00, EmpCardApplet.INS_GET_INFO, menuCase, (byte) 0);
        return CardTerminalHelper.getResponseString(r) + " (SW: " + CardTerminalHelper.toHexWord(r.getSW()) + ")";
    }

    private static PublicKey fetchPublicKeyFromCard(CardSimulator sim) throws Exception {
        ResponseAPDU rMod = CardTerminalHelper.sendCommand(
                sim, (byte) 0x00, PinRsaSignApplet.INS_GET_PUBLIC_KEY, (byte) 0x01, (byte) 0x00);
        ResponseAPDU rExp = CardTerminalHelper.sendCommand(
                sim, (byte) 0x00, PinRsaSignApplet.INS_GET_PUBLIC_KEY, (byte) 0x02, (byte) 0x00);

        BigInteger modulus = new BigInteger(1, rMod.getData());
        BigInteger exponent = new BigInteger(1, rExp.getData());
        RSAPublicKeySpec spec = new RSAPublicKeySpec(modulus, exponent);
        return KeyFactory.getInstance("RSA").generatePublic(spec);
    }

    private static boolean verifyOnHost(PublicKey pubKey, byte[] data, byte[] signature) throws Exception {
        Signature sig = Signature.getInstance("SHA1withRSA");
        sig.initVerify(pubKey);
        sig.update(data);
        return sig.verify(signature);
    }
}
