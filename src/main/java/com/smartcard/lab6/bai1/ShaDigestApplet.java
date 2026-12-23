package com.smartcard.lab6.bai1;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.security.MessageDigest;

/**
 * BÀI THỰC HÀNH SỐ 6 - MỤC 6.1 (Applet1):
 * Tính toán tóm lược thông điệp (Hàm băm SHA-1) bằng lớp MessageDigest.
 *
 * AID mặc định theo tài liệu: 11 22 33 44 55 06 01 ("11223344550601")
 * - INS 0x00:
 *   + Nếu Lc == 0 (gửi 00 00 01 02): Băm 3 mảng cố định m1={01,02}, m2={03,04,05}, m3={06,07}
 *     bằng update() + doFinal() -> Kết quả: 8C 1F 28 FC 2F 48 C2 71 D6 C4 98 F0 F2 49 CD DE 36 5C 54 C5
 *   + Nếu Lc > 0: Băm trực tiếp dữ liệu do Host gửi xuống bằng doFinal().
 */
public class ShaDigestApplet extends Applet {

    public static final String AID_HEX = "11223344550601";
    public static final byte INS_HASH = (byte) 0x00;

    private MessageDigest sha;
    private byte[] m1;
    private byte[] m2;
    private byte[] m3;

    protected ShaDigestApplet() {
        sha = MessageDigest.getInstance(MessageDigest.ALG_SHA, false);
        m1 = new byte[] { 0x01, 0x02 };
        m2 = new byte[] { 0x03, 0x04, 0x05 };
        m3 = new byte[] { 0x06, 0x07 };
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new ShaDigestApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();

        switch (buf[ISO7816.OFFSET_INS]) {
            case INS_HASH:
                short ret;
                if (bytesRead > 0) {
                    // Nếu Host gửi thông điệp tùy chỉnh xuống, băm trực tiếp qua doFinal
                    ret = sha.doFinal(buf, ISO7816.OFFSET_CDATA, bytesRead, buf, (short) 0);
                } else {
                    // Theo đúng ví dụ Applet1 trong tài liệu: update(m1) -> update(m2) -> doFinal(m3)
                    sha.update(m1, (short) 0, (short) m1.length);
                    sha.update(m2, (short) 0, (short) m2.length);
                    ret = sha.doFinal(m3, (short) 0, (short) m3.length, buf, (short) 0);
                }
                apdu.setOutgoingAndSend((short) 0, ret);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}
