package com.smartcard.lab1.bai2;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 1 - BÀI 2:
 * Tạo Applet có 3 chức năng (giá trị các trường đã được fix sẵn từ đầu):
 * - Chức năng 1 (INS 0x01): In ra họ tên
 * - Chức năng 2 (INS 0x02): In ra ngày sinh
 * - Chức năng 3 (INS 0x03): In ra họ tên và ngày sinh
 * - AID: F000000102
 */
public class FixedInfoApplet extends Applet {

    public static final String AID_HEX = "F000000102";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    public static final byte INS_GET_NAME = (byte) 0x01;
    public static final byte INS_GET_DOB = (byte) 0x02;
    public static final byte INS_GET_BOTH = (byte) 0x03;

    private static final byte[] HO_TEN = {
        'H', 'O', ' ', 'D', 'U', 'C', ' ', 'V', 'I', 'N', 'H'
    };

    private static final byte[] NGAY_SINH = {
        '0', '7', '/', '0', '1', '/', '2', '0', '0', '4'
    };

    private static final byte[] SEPARATOR = { ' ', '-', ' ' };

    protected FixedInfoApplet() {
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new FixedInfoApplet();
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

        switch (ins) {
            case INS_GET_NAME:
                sendBytes(apdu, HO_TEN);
                break;

            case INS_GET_DOB:
                sendBytes(apdu, NGAY_SINH);
                break;

            case INS_GET_BOTH:
                sendBoth(apdu);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void sendBytes(APDU apdu, byte[] data) {
        byte[] buffer = apdu.getBuffer();
        short len = (short) data.length;
        Util.arrayCopyNonAtomic(data, (short) 0, buffer, (short) 0, len);
        apdu.setOutgoingAndSend((short) 0, len);
    }

    private void sendBoth(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        short offset = 0;

        Util.arrayCopyNonAtomic(HO_TEN, (short) 0, buffer, offset, (short) HO_TEN.length);
        offset += (short) HO_TEN.length;

        Util.arrayCopyNonAtomic(SEPARATOR, (short) 0, buffer, offset, (short) SEPARATOR.length);
        offset += (short) SEPARATOR.length;

        Util.arrayCopyNonAtomic(NGAY_SINH, (short) 0, buffer, offset, (short) NGAY_SINH.length);
        offset += (short) NGAY_SINH.length;

        apdu.setOutgoingAndSend((short) 0, offset);
    }
}
