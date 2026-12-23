package com.smartcard.bai1;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI 1: Tạo Applet in ra chữ "Hello"
 * - AID: F000000001
 * - CLA: 0x00
 * - INS: 0x01 (INS_SAY_HELLO)
 */
public class HelloApplet extends Applet {

    public static final String AID_HEX = "F000000001";
    public static final byte CLA_DEFAULT = (byte) 0x00;
    public static final byte INS_SAY_HELLO = (byte) 0x01;

    // Mảng byte chứa chuỗi "Hello"
    private static final byte[] HELLO = {'H', 'e', 'l', 'l', 'o'};

    protected HelloApplet() {
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new HelloApplet();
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

        if (ins == INS_SAY_HELLO) {
            short len = (short) HELLO.length;
            Util.arrayCopyNonAtomic(HELLO, (short) 0, buffer, (short) 0, len);
            apdu.setOutgoingAndSend((short) 0, len);
        } else {
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}
