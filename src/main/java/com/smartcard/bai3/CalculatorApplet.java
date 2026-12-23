package com.smartcard.bai3;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/** 
 * BÀI 3: Máy tính bỏ túi (Calculator)
 * Các chức năng cơ bản:
 * - INS 0x01: CỘNG (+)
 * - INS 0x02: TRỪ  (-)
 * - INS 0x03: NHÂN (*)
 * - INS 0x04: CHIA (/) -> Bắt lỗi chia cho 0 ném SW_WRONG_DATA (0x6A80)
 *
 * Nhận toán hạng a, b qua P1, P2 (hoặc qua Data field nếu số lớn).
 * Trả về chuỗi kết quả ASCII (ví dụ chuỗi "2" cho phép 1+1).
 */
public class CalculatorApplet extends Applet {

    public static final String AID_HEX = "F000000003";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    public static final byte INS_ADD = (byte) 0x01;
    public static final byte INS_SUB = (byte) 0x02;
    public static final byte INS_MUL = (byte) 0x03;
    public static final byte INS_DIV = (byte) 0x04;

    protected CalculatorApplet() {
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new CalculatorApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buffer = apdu.getBuffer();
        byte cla = buffer[ISO7816.OFFSET_CLA];
        byte ins = buffer[ISO7816.OFFSET_INS];

        if (cla != CLA_DEFAULT && cla != (byte) 0x80) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }

        short a;
        short b;

        // Nếu có Data gửi kèm (Lc >= 4), đọc 2 số short từ Data field; ngược lại đọc từ P1, P2
        byte lc = buffer[ISO7816.OFFSET_LC];
        if (lc >= 4) {
            apdu.setIncomingAndReceive();
            a = Util.getShort(buffer, ISO7816.OFFSET_CDATA);
            b = Util.getShort(buffer, (short) (ISO7816.OFFSET_CDATA + 2));
        } else {
            a = (short) (buffer[ISO7816.OFFSET_P1] & 0xFF);
            b = (short) (buffer[ISO7816.OFFSET_P2] & 0xFF);
        }

        short result = 0;

        switch (ins) {
            case INS_ADD:
                result = (short) (a + b);
                break;

            case INS_SUB:
                result = (short) (a - b);
                break;

            case INS_MUL:
                result = (short) (a * b);
                break;

            case INS_DIV:
                if (b == 0) {
                    // Lỗi toán học: Không thể chia cho 0
                    ISOException.throwIt(ISO7816.SW_WRONG_DATA);
                }
                result = (short) (a / b);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }

        // Chuyển kết quả short thành chuỗi ASCII trong buffer và gửi về host
        short len = shortToAscii(result, buffer, (short) 0);
        apdu.setOutgoingAndSend((short) 0, len);
    }

    /**
     * Chuyển một số short thành chuỗi byte ASCII (thuần Java Card, không dùng String).
     */
    private short shortToAscii(short val, byte[] outBuf, short outOffset) {
        if (val == 0) {
            outBuf[outOffset] = '0';
            return 1;
        }

        short len = 0;
        boolean negative = false;
        if (val < 0) {
            negative = true;
            val = (short) -val;
        }

        // Mảng tạm chứa các chữ số đảo ngược
        byte[] temp = new byte[8];
        short tempIdx = 0;

        while (val > 0) {
            short digit = (short) (val % 10);
            temp[tempIdx++] = (byte) ('0' + digit);
            val = (short) (val / 10);
        }

        if (negative) {
            outBuf[(short) (outOffset + len++)] = '-';
        }

        for (short i = (short) (tempIdx - 1); i >= 0; i--) {
            outBuf[(short) (outOffset + len++)] = temp[i];
        }

        return len;
    }
}
