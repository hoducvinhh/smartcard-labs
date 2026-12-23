package com.smartcard.lab6.bai2;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.security.InitializedMessageDigest;
import javacard.security.MessageDigest;

/**
 * BÀI THỰC HÀNH SỐ 6 - MỤC 6.1 (Applet2):
 * Tính toán tóm lược thông điệp sử dụng InitializedMessageDigest (Java Card 2.2.2+).
 *
 * AID mặc định theo tài liệu: 11 22 33 44 55 06 02 ("11223344550602")
 */
public class InitializedShaApplet extends Applet {

    public static final String AID_HEX = "11223344550602";
    public static final byte INS_HASH = (byte) 0x00;

    private InitializedMessageDigest sha;
    private byte[] m1;
    private byte[] m2;
    private byte[] m3;

    protected InitializedShaApplet() {
        sha = MessageDigest.getInitializedMessageDigestInstance(MessageDigest.ALG_SHA, false);
        m1 = new byte[] { 0x01, 0x02 };
        m2 = new byte[] { 0x03, 0x04, 0x05 };
        m3 = new byte[] { 0x06, 0x07 };
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new InitializedShaApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        apdu.setIncomingAndReceive();

        switch (buf[ISO7816.OFFSET_INS]) {
            case INS_HASH:
                sha.update(m1, (short) 0, (short) m1.length);
                sha.update(m2, (short) 0, (short) m2.length);
                short ret = sha.doFinal(m3, (short) 0, (short) m3.length, buf, (short) 0);
                apdu.setOutgoingAndSend((short) 0, ret);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}
