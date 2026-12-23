package com.smartcard.bai2;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI 2: Applet có 3 chức năng được fix sẵn từ đầu:
 * - Chức năng 1 (INS 0x01): In ra họ tên
 * - Chức năng 2 (INS 0x02): In ra ngày sinh
 * - Chức năng 3 (INS 0x03): In ra cả họ tên và ngày sinh
 */
public class InfoFixedApplet extends Applet {

    public static final String AID_HEX = "F000000002";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    public static final byte INS_GET_NAME = (byte) 0x01;
    public static final byte INS_GET_DOB = (byte) 0x02;
    public static final byte INS_GET_ALL = (byte) 0x03;

    // Các trường thông tin được fix sẵn từ đầu (có thể thay đổi giá trị tại đây)
    public static final byte[] FULL_NAME = {
        'N', 'G', 'U', 'Y', 'E', 'N', ' ', 'V', 'A', 'N', ' ', 'A'
    };

    public static final byte[] BIRTH_DATE = {
        '0', '1', '/', '0', '1', '/', '2', '0', '0', '3'
    };

    private static final byte[] SEPARATOR = {' ', '-', ' '};

    protected InfoFixedApplet() {
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new InfoFixedApplet();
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
                sendFixedData(apdu, FULL_NAME);
                break;

            case INS_GET_DOB:
                sendFixedData(apdu, BIRTH_DATE);
                break;

            case INS_GET_ALL:
                sendBothInfo(apdu);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void sendFixedData(APDU apdu, byte[] data) {
        byte[] buffer = apdu.getBuffer();
        short len = (short) data.length;
        Util.arrayCopyNonAtomic(data, (short) 0, buffer, (short) 0, len);
        apdu.setOutgoingAndSend((short) 0, len);
    }

    private void sendBothInfo(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        short offset = 0;

        // 1. Chép họ tên
        Util.arrayCopyNonAtomic(FULL_NAME, (short) 0, buffer, offset, (short) FULL_NAME.length);
        offset += (short) FULL_NAME.length;

        // 2. Chép dấu phân cách " - "
        Util.arrayCopyNonAtomic(SEPARATOR, (short) 0, buffer, offset, (short) SEPARATOR.length);
        offset += (short) SEPARATOR.length;

        // 3. Chép ngày sinh
        Util.arrayCopyNonAtomic(BIRTH_DATE, (short) 0, buffer, offset, (short) BIRTH_DATE.length);
        offset += (short) BIRTH_DATE.length;

        apdu.setOutgoingAndSend((short) 0, offset);
    }
}
