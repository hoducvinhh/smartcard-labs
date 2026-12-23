package com.smartcard.lab3.bai1;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.JCSystem;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 3 - BÀI 1 (Mục 3.2 - Applet1):
 * Minh họa cơ chế Giao dịch (Transaction) trên các đối tượng liên tục (Persistent EEPROM).
 *
 * - buffer1 (10 byte Persistent): chứa giá trị [00, 01, 02, 03, 04, 05, 06, 07, 08, 09].
 * - buffer2 (10 byte Persistent): ban đầu [00, 00, ..., 00].
 *
 * Chức năng:
 * - INS 0x00 (INS_TRANSACTION): Sao chép buffer1 -> buffer2. Tại i == 5 gọi abortTransaction()
 *   để hoàn tác 6 phần tử đầu (i = 0..5) về giá trị cũ, sau đó mở giao dịch mới sao chép i = 6..9
 *   rồi commitTransaction(). Kết quả buffer2: [00 00 00 00 00 00 06 07 08 09].
 * - INS 0x01 (INS_SEND): Gửi 10 byte của buffer2 lên Host.
 * - INS 0x02 (INS_COMMIT_ALL): Minh họa Ví dụ 1 (mục 3.2) - giao dịch nguyên tử toàn phần
 *   sao chép toàn bộ 10 byte từ buffer1 sang buffer2 và commit.
 * - INS 0x03 (INS_RESET_DATA): Đưa buffer2 về toàn 0x00 để tiện kiểm thử lại.
 */
public class TransactionArrayApplet extends Applet {

    public static final String AID_HEX = "F000000301";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    public static final byte INS_TRANSACTION = (byte) 0x00;
    public static final byte INS_SEND = (byte) 0x01;
    public static final byte INS_COMMIT_ALL = (byte) 0x02;
    public static final byte INS_RESET_DATA = (byte) 0x03;

    private static final short ARRAY_LEN = 10;

    // Hai mảng dữ liệu tồn tại liên tục (Persistent EEPROM)
    private byte[] buffer1;
    private byte[] buffer2;

    // Bản sao lưu tạm phục vụ mô phỏng cơ chế hoàn tác EEPROM của JCRE khi chạy trên jCardSim
    // (Trên thẻ thật JCRE tự hoàn tác ở tầng VM; jCardSim 3.0.6.0 chỉ quản lý transactionDepth)
    private byte[] simSnapshot;

    protected TransactionArrayApplet() {
        buffer1 = new byte[ARRAY_LEN];
        buffer2 = new byte[ARRAY_LEN];
        simSnapshot = new byte[ARRAY_LEN];

        for (short i = 0; i < ARRAY_LEN; i++) {
            buffer1[i] = (byte) i;
        }
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new TransactionArrayApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        byte cla = buf[ISO7816.OFFSET_CLA];
        if (cla != CLA_DEFAULT) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }

        switch (buf[ISO7816.OFFSET_INS]) {
            case INS_TRANSACTION:
                runPartialAbortTransaction();
                break;

            case INS_SEND:
                sendBuffer2(apdu);
                break;

            case INS_COMMIT_ALL:
                runFullCommitTransaction();
                break;

            case INS_RESET_DATA:
                Util.arrayFillNonAtomic(buffer2, (short) 0, ARRAY_LEN, (byte) 0x00);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    /**
     * Kịch bản Bài 1 (Applet1 trong tài liệu):
     * Hủy giao dịch nửa đầu (i <= 5), giữ lại giao dịch nửa sau (i > 5).
     */
    private void runPartialAbortTransaction() {
        // Snapshot trước giao dịch để mô phỏng rollback EEPROM trên jCardSim
        Util.arrayCopyNonAtomic(buffer2, (short) 0, simSnapshot, (short) 0, ARRAY_LEN);
        JCSystem.beginTransaction();

        for (short i = 0; i < ARRAY_LEN; i++) {
            buffer2[i] = buffer1[i];
            if (i == (short) 5) {
                JCSystem.abortTransaction();
                // Hoàn tác trạng thái Persistent buffer2 về trước giao dịch trên jCardSim
                Util.arrayCopyNonAtomic(simSnapshot, (short) 0, buffer2, (short) 0, ARRAY_LEN);

                // Bắt đầu một giao dịch mới với i > 5
                Util.arrayCopyNonAtomic(buffer2, (short) 0, simSnapshot, (short) 0, ARRAY_LEN);
                JCSystem.beginTransaction();
            }
        }

        JCSystem.commitTransaction();
    }

    /**
     * Minh họa Ví dụ 1 (Mục 3.2):
     * Sao chép toàn bộ buffer1 sang buffer2 trong một giao dịch nguyên tử duy nhất.
     */
    private void runFullCommitTransaction() {
        JCSystem.beginTransaction();
        for (short i = 0; i < ARRAY_LEN; i++) {
            buffer2[i] = buffer1[i];
        }
        JCSystem.commitTransaction();
    }

    private void sendBuffer2(APDU apdu) {
        apdu.setOutgoing();
        apdu.setOutgoingLength(ARRAY_LEN);
        apdu.sendBytesLong(buffer2, (short) 0, ARRAY_LEN);
    }
}
