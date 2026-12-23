package com.smartcard.lab3.bai2;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.JCSystem;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 3 - BÀI 2 (Mục 3.3):
 * Kiểm chứng phạm vi áp dụng của giao dịch (Transaction) với 3 loại biến/đối tượng:
 * 1. buffer1 (3 byte): Đối tượng liên tục (Persistent EEPROM) -> CÓ tham gia giao dịch (bị hoàn tác khi abort).
 * 2. buffer2 (3 byte): Đối tượng tạm thời (Transient RAM - CLEAR_ON_RESET) -> KHÔNG tham gia giao dịch.
 * 3. a_local (1 byte): Biến cục bộ trên Stack (RAM) -> KHÔNG tham gia giao dịch.
 *
 * Chức năng:
 * - INS 0x00 (INS_TEST_ABORT): Cập nhật cả 3 trong giao dịch rồi gọi abortTransaction().
 *   Kết quả trả về (7 byte): [00 00 00] [02 04 06] [01] + SW 9000.
 * - INS 0x01 (INS_TEST_COMMIT): Cập nhật cả 3 trong giao dịch rồi gọi commitTransaction() để đối chiếu.
 *   Kết quả trả về (7 byte): [01 02 03] [02 04 06] [01] + SW 9000.
 */
public class TransactionScopeApplet extends Applet {

    public static final String AID_HEX = "F000000302";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    public static final byte INS_TEST_ABORT = (byte) 0x00;
    public static final byte INS_TEST_COMMIT = (byte) 0x01;

    private static final short PART_LEN = 3;

    // 1. Đối tượng liên tục (Persistent EEPROM)
    private byte[] buffer1;
    // Bản sao lưu mô phỏng hoàn tác EEPROM của JCRE khi chạy trên jCardSim
    private byte[] simSnapshot;

    // 2. Đối tượng tạm thời (Transient RAM - CLEAR_ON_RESET)
    private byte[] buffer2;

    protected TransactionScopeApplet() {
        buffer1 = new byte[PART_LEN];
        simSnapshot = new byte[PART_LEN];
        buffer2 = JCSystem.makeTransientByteArray(PART_LEN, JCSystem.CLEAR_ON_RESET);
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new TransactionScopeApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        if (buf[ISO7816.OFFSET_CLA] != CLA_DEFAULT) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }

        byte ins = buf[ISO7816.OFFSET_INS];
        if (ins != INS_TEST_ABORT && ins != INS_TEST_COMMIT) {
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }

        // Đặt lại dữ liệu gốc về 0 để mỗi lần gọi lệnh phản ánh sạch kết quả thử nghiệm
        Util.arrayFillNonAtomic(buffer1, (short) 0, PART_LEN, (byte) 0x00);
        Util.arrayFillNonAtomic(buffer2, (short) 0, PART_LEN, (byte) 0x00);

        // Snapshot Persistent buffer1 trước giao dịch (mô phỏng JCRE trên jCardSim)
        Util.arrayCopyNonAtomic(buffer1, (short) 0, simSnapshot, (short) 0, PART_LEN);

        JCSystem.beginTransaction();
        for (byte i = 0; i < PART_LEN; i++) {
            buffer1[i] = (byte) (i + 1);           // 01 02 03 (Persistent)
            buffer2[i] = (byte) (2 * (i + 1));     // 02 04 06 (Transient RAM)
        }
        byte aLocal = 1;                           // 01       (Biến cục bộ Stack RAM)

        if (ins == INS_TEST_ABORT) {
            JCSystem.abortTransaction();
            // Trên thẻ thật JCRE tự khôi phục buffer1 (Persistent) về 00 00 00;
            // buffer2 (Transient) và aLocal (Stack) KHÔNG bị hoàn tác.
            Util.arrayCopyNonAtomic(simSnapshot, (short) 0, buffer1, (short) 0, PART_LEN);
        } else {
            JCSystem.commitTransaction();
        }

        // Gửi 7 byte kết quả về Host: buffer1 (3) + buffer2 (3) + aLocal (1)
        apdu.setOutgoing();
        apdu.setOutgoingLength((short) 7);
        apdu.sendBytesLong(buffer1, (short) 0, PART_LEN);
        apdu.sendBytesLong(buffer2, (short) 0, PART_LEN);
        Util.arrayFillNonAtomic(buf, (short) 0, (short) 1, aLocal);
        apdu.sendBytes((short) 0, (short) 1);
    }
}
