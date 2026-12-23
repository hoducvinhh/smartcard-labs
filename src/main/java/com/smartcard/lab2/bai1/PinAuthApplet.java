package com.smartcard.lab2.bai1;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 2 - BÀI 1:
 * Applet xác thực mã PIN với biến đếm số lần nhập sai wrongTryCounter.
 * 
 * ĐẶC TÍNH BỘ NHỚ:
 * - wrongTryCounter là BIẾN BỀN VỮNG (PERSISTENT MEMORY / EEPROM):
 *   Không bị mất khi thẻ bị reset hoặc mất nguồn.
 *   Ngăn chặn kẻ gian tấn công Brute-force dò mật khẩu bằng cách reset thẻ.
 */
public class PinAuthApplet extends Applet {

    public static final String AID_HEX = "F000000201";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    // Các lệnh INS
    public static final byte INS_VERIFY = (byte) 0x20;       // Xác thực PIN
    public static final byte INS_GET_STATUS = (byte) 0x22;   // Lấy trạng thái bộ đếm
    public static final byte INS_UNBLOCK = (byte) 0x2C;      // Mở khóa thẻ / reset counter (Admin)
    public static final byte INS_CHANGE_PIN = (byte) 0x24;   // Đổi mã PIN mới

    // Số lần sai tối đa cho phép
    public static final byte MAX_WRONG_TRIES = (byte) 3;

    // Các mã trạng thái SW
    public static final short SW_PIN_BLOCKED = (short) 0x6983;             // Thẻ đã bị khóa do sai quá số lần
    public static final short SW_SECURITY_NOT_SATISFIED = (short) 0x6982;  // Chưa xác thực quyền

    // DỮ LIỆU LƯU TRONG BỘ NHỚ BỀN VỮNG (EEPROM):
    // 1. Biến đếm số lần sai: BẮT BUỘC lưu trong EEPROM để chống reset thẻ
    private byte wrongTryCounter;

    // 2. Mã PIN bí mật lưu trong EEPROM (Mặc định: "1234")
    private byte[] pinCode;
    private static final byte PIN_LENGTH = 4;

    protected PinAuthApplet() {
        wrongTryCounter = 0;
        pinCode = new byte[] { '1', '2', '3', '4' };
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new PinAuthApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buffer = apdu.getBuffer();
        byte cla = buffer[ISO7816.OFFSET_CLA];
        byte ins = buffer[ISO7816.OFFSET_INS];

        if (cla != CLA_DEFAULT) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }

        switch (ins) {
            case INS_VERIFY:
                verifyPin(apdu);
                break;

            case INS_GET_STATUS:
                getStatus(apdu);
                break;

            case INS_UNBLOCK:
                unblockPin(apdu);
                break;

            case INS_CHANGE_PIN:
                changePin(apdu);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    /**
     * Xác thực mã PIN gửi từ Host.
     * - Nếu thẻ đã bị khóa (wrongTryCounter >= 3): Từ chối ngay lập tức (SW: 6983).
     * - Nếu đúng PIN: Reset wrongTryCounter = 0, trả về 90 00.
     * - Nếu sai PIN: Tăng wrongTryCounter lên 1.
     *   + Nếu đạt 3 lần: Ném SW 6983 (Khóa thẻ).
     *   + Nếu chưa đạt 3 lần: Ném SW 63Cx (Trong đó x là số lượt còn lại).
     */
    private void verifyPin(APDU apdu) {
        // 1. Kiểm tra xem thẻ đã bị khóa chưa
        if (wrongTryCounter >= MAX_WRONG_TRIES) {
            ISOException.throwIt(SW_PIN_BLOCKED);
        }

        byte[] buffer = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();

        // 2. Kiểm tra độ dài PIN gửi xuống
        if (bytesRead != PIN_LENGTH) {
            recordWrongTry();
            ISOException.throwIt(ISO7816.SW_WRONG_DATA);
        }

        // 3. So khớp mã PIN
        boolean match = (Util.arrayCompare(buffer, ISO7816.OFFSET_CDATA, pinCode, (short) 0, PIN_LENGTH) == 0);

        if (match) {
            // Nhập đúng PIN -> Reset biến đếm về 0
            wrongTryCounter = 0;
            // Thành công (Tự động trả về 90 00)
        } else {
            // Nhập sai PIN -> Tăng biến đếm và báo số lần còn lại
            recordWrongTry();
        }
    }

    /**
     * Ghi nhận 1 lần nhập sai vào bộ nhớ EEPROM bền vững.
     */
    private void recordWrongTry() {
        wrongTryCounter++;
        if (wrongTryCounter >= MAX_WRONG_TRIES) {
            // Đã đạt giới hạn tối đa -> Khóa thẻ vĩnh viễn
            ISOException.throwIt(SW_PIN_BLOCKED);
        } else {
            // Còn lượt -> Báo mã 0x63Cx (x = số lần còn lại) theo chuẩn ISO 7816-4
            byte remaining = (byte) (MAX_WRONG_TRIES - wrongTryCounter);
            ISOException.throwIt((short) (0x63C0 | (remaining & 0x0F)));
        }
    }

    /**
     * Lấy trạng thái hiện tại của PIN.
     * Trả về 3 byte: [wrongTryCounter, MAX_WRONG_TRIES, isLocked (1/0)]
     */
    private void getStatus(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        buffer[0] = wrongTryCounter;
        buffer[1] = MAX_WRONG_TRIES;
        buffer[2] = (byte) (wrongTryCounter >= MAX_WRONG_TRIES ? 1 : 0);

        apdu.setOutgoingAndSend((short) 0, (short) 3);
    }

    /**
     * Mở khóa thẻ / Reset biến đếm (Chức năng Admin/PUK).
     */
    private void unblockPin(APDU apdu) {
        wrongTryCounter = 0;
    }

    /**
     * Đổi mã PIN mới (Chỉ cho phép khi thẻ chưa bị khóa).
     */
    private void changePin(APDU apdu) {
        if (wrongTryCounter >= MAX_WRONG_TRIES) {
            ISOException.throwIt(SW_PIN_BLOCKED);
        }

        byte[] buffer = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();

        if (bytesRead != PIN_LENGTH) {
            ISOException.throwIt(ISO7816.SW_WRONG_DATA);
        }

        Util.arrayCopy(buffer, ISO7816.OFFSET_CDATA, pinCode, (short) 0, PIN_LENGTH);
        wrongTryCounter = 0;
    }
}
