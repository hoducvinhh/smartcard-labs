package com.smartcard.dieukien2026.bai2;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.JCSystem;
import javacard.framework.Util;

/**
 * BÀI ĐIỀU KIỆN 2026-2027 - BÀI 2:
 * Applet nhận dữ liệu (maNV, hoTenNV, phongBan, ngayVaoLam) lưu vào byte[] tempBuffer.
 * Sau khi gửi xong / hoặc in xong thì giải phóng (xóa sạch) bộ đệm đó đi.
 * - AID: F000002602
 * - INS 0x10: Nhập dữ liệu vào tempBuffer (Transient RAM)
 * - INS 0x20: Xuất dữ liệu từ tempBuffer và giải phóng ngay sau khi in
 * - INS 0x21: Giải phóng (xóa) trực tiếp dữ liệu trong tempBuffer
 * - INS 0x30: Kiểm tra độ dài hiện tại của dữ liệu trong tempBuffer
 */
public class EmployeeTempBufferApplet extends Applet {

    public static final String AID_HEX = "F000002602";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    public static final byte INS_SET_DATA = (byte) 0x10;
    public static final byte INS_PRINT_AND_CLEAR = (byte) 0x20;
    public static final byte INS_CLEAR_BUFFER = (byte) 0x21;
    public static final byte INS_CHECK_BUFFER = (byte) 0x30;

    private static final short BUFFER_SIZE = 256;

    // Khai báo ở cấp lớp và cấp phát 1 lần trong Transient RAM (CLEAR_ON_DESELECT)
    private byte[] tempBuffer;
    private short[] tempLength;

    protected EmployeeTempBufferApplet() {
        tempBuffer = JCSystem.makeTransientByteArray(BUFFER_SIZE, JCSystem.CLEAR_ON_DESELECT);
        tempLength = JCSystem.makeTransientShortArray((short) 1, JCSystem.CLEAR_ON_DESELECT);
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new EmployeeTempBufferApplet();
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

        switch (buf[ISO7816.OFFSET_INS]) {
            case INS_SET_DATA:
                setData(apdu);
                break;

            case INS_PRINT_AND_CLEAR:
                printAndClear(apdu);
                break;

            case INS_CLEAR_BUFFER:
                clearTempBuffer();
                break;

            case INS_CHECK_BUFFER:
                Util.setShort(buf, (short) 0, tempLength[0]);
                apdu.setOutgoingAndSend((short) 0, (short) 2);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void setData(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();
        if (bytesRead == 0 || bytesRead > BUFFER_SIZE) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }
        clearTempBuffer();
        Util.arrayCopyNonAtomic(buf, ISO7816.OFFSET_CDATA, tempBuffer, (short) 0, bytesRead);
        tempLength[0] = bytesRead;
    }

    private void printAndClear(APDU apdu) {
        if (tempLength[0] == 0) {
            ISOException.throwIt(ISO7816.SW_DATA_INVALID);
        }
        byte[] buf = apdu.getBuffer();
        short len = tempLength[0];
        Util.arrayCopyNonAtomic(tempBuffer, (short) 0, buf, (short) 0, len);
        clearTempBuffer();
        apdu.setOutgoingAndSend((short) 0, len);
    }

    /**
     * Lệnh giải phóng / xóa sạch dữ liệu trong bộ đệm tạm tempBuffer.
     */
    private void clearTempBuffer() {
        Util.arrayFillNonAtomic(tempBuffer, (short) 0, BUFFER_SIZE, (byte) 0x00);
        tempLength[0] = 0;
    }
}
