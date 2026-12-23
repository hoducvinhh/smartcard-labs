package com.smartcard.lab1.bai1;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 1 - BÀI 1:
 * Tạo Applet in ra chữ "Xin chao, KMA".
 * - AID: F000000101
 * - CLA: 0x00
 * - INS: 0x01 (In ra chuỗi "Xin chao, KMA")
 */
public class KmaHelloApplet extends Applet {

    public static final String AID_HEX = "F000000101";
    public static final byte CLA_DEFAULT = (byte) 0x00;
    public static final byte INS_XIN_CHAO = (byte) 0x01;

    private static final byte[] MESSAGE = {
        'X', 'i', 'n', ' ', 'c', 'h', 'a', 'o', ',', ' ', 'K', 'M', 'A'
    };

    protected KmaHelloApplet() {
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new KmaHelloApplet();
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

        if (ins == INS_XIN_CHAO) {
            short len = (short) MESSAGE.length;
            Util.arrayCopyNonAtomic(MESSAGE, (short) 0, buffer, (short) 0, len);
            apdu.setOutgoingAndSend((short) 0, len);
        } else {
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}
