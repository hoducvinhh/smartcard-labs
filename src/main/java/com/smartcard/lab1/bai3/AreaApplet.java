package com.smartcard.lab1.bai3;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 1 - BÀI 3:
 * Tạo Applet tính diện tích các hình: Hình vuông, Hình chữ nhật.
 * - AID: F000000103
 * - INS 0x01 (INS_SQUARE): Tính diện tích hình vuông (cạnh a) -> S = a * a
 *   + Truyền a qua P1 (nếu 1..255) hoặc qua Data 2 byte short (nếu Lc >= 2).
 * - INS 0x02 (INS_RECTANGLE): Tính diện tích hình chữ nhật (chiều dài a, chiều rộng b) -> S = a * b
 *   + Truyền a qua P1, b qua P2 (nếu Lc == 0) hoặc qua Data 4 byte (2 short) nếu Lc >= 4.
 * - Kiểm tra lỗi: cạnh <= 0 hoặc tràn phạm vi short (> 32767) ném SW_WRONG_DATA (0x6A80).
 * - Trả về chuỗi ASCII của giá trị diện tích (ví dụ "25", "24").
 */
public class AreaApplet extends Applet {

    public static final String AID_HEX = "F000000103";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    public static final byte INS_SQUARE = (byte) 0x01;
    public static final byte INS_RECTANGLE = (byte) 0x02;

    protected AreaApplet() {
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new AreaApplet();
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

        short bytesRead = apdu.setIncomingAndReceive();
        short area = 0;

        switch (ins) {
            case INS_SQUARE: {
                short side = (bytesRead >= 2)
                        ? Util.getShort(buffer, ISO7816.OFFSET_CDATA)
                        : (short) (buffer[ISO7816.OFFSET_P1] & 0xFF);
                if (side <= 0 || side > (short) 181) {
                    // Cạnh <= 0 hoặc vượt 181 (vì 182^2 > 32767 tràn kiểu short Java Card)
                    ISOException.throwIt(ISO7816.SW_WRONG_DATA);
                }
                area = (short) (side * side);
                break;
            }

            case INS_RECTANGLE: {
                short length;
                short width;
                if (bytesRead >= 4) {
                    length = Util.getShort(buffer, ISO7816.OFFSET_CDATA);
                    width = Util.getShort(buffer, (short) (ISO7816.OFFSET_CDATA + 2));
                } else {
                    length = (short) (buffer[ISO7816.OFFSET_P1] & 0xFF);
                    width = (short) (buffer[ISO7816.OFFSET_P2] & 0xFF);
                }

                if (length <= 0 || width <= 0 || length > (short) (32767 / width)) {
                    ISOException.throwIt(ISO7816.SW_WRONG_DATA);
                }
                area = (short) (length * width);
                break;
            }

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }

        short len = shortToAscii(area, buffer, (short) 0);
        apdu.setOutgoingAndSend((short) 0, len);
    }

    private short shortToAscii(short val, byte[] outBuf, short outOffset) {
        if (val == 0) {
            outBuf[outOffset] = '0';
            return 1;
        }

        byte[] temp = new byte[8];
        short tempIdx = 0;

        while (val > 0) {
            short digit = (short) (val % 10);
            temp[tempIdx++] = (byte) ('0' + digit);
            val = (short) (val / 10);
        }

        short len = 0;
        for (short i = (short) (tempIdx - 1); i >= 0; i--) {
            outBuf[(short) (outOffset + len++)] = temp[i];
        }
        return len;
    }
}
