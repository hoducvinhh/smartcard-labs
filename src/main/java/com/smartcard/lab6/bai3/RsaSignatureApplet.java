package com.smartcard.lab6.bai3;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.security.KeyBuilder;
import javacard.security.KeyPair;
import javacard.security.RSAPrivateKey;
import javacard.security.RSAPublicKey;
import javacard.security.Signature;

/**
 * BÀI THỰC HÀNH SỐ 6 - MỤC 6.2 (Applet3_RSA):
 * Ký và kiểm tra chữ ký số bằng thuật toán RSA 1024-bit + SHA-1 PKCS#1.
 *
 * AID mặc định theo tài liệu: 11 22 33 44 55 06 03 ("11223344550603")
 * - INS 0x00 (INS_SIGN): Dùng Private Key ký trên dữ liệu s1, s2, s3 -> trả về 128 byte chữ ký.
 * - INS 0x01 (INS_VERIFY): Dùng Public Key xác minh chữ ký trong sig_buffer -> trả về 0x01 (true) hoặc 0x00 (false).
 * - INS 0x02 (INS_TAMPER_VERIFY): Thử thay đổi dữ liệu trước khi verify để chứng minh tính toàn vẹn -> trả về 0x00.
 */
public class RsaSignatureApplet extends Applet {

    public static final String AID_HEX = "11223344550603";

    public static final byte INS_SIGN = (byte) 0x00;
    public static final byte INS_VERIFY = (byte) 0x01;
    public static final byte INS_TAMPER_VERIFY = (byte) 0x02;

    private RSAPrivateKey rsaPrivKey;
    private RSAPublicKey rsaPubKey;
    private Signature rsaSig;

    private byte[] s1;
    private byte[] s2;
    private byte[] s3;
    private byte[] sigBuffer;
    private short sigLen;

    protected RsaSignatureApplet() {
        s1 = new byte[] { 0x01, 0x02, 0x03 };
        s2 = new byte[] { 0x04, 0x05 };
        s3 = new byte[] { 0x06, 0x07, 0x08 };
        sigLen = (short) (KeyBuilder.LENGTH_RSA_1024 / 8); // 128 byte
        sigBuffer = new byte[sigLen];

        rsaSig = Signature.getInstance(Signature.ALG_RSA_SHA_PKCS1, false);

        KeyPair keyPair = new KeyPair(KeyPair.ALG_RSA, KeyBuilder.LENGTH_RSA_1024);
        keyPair.genKeyPair();
        rsaPrivKey = (RSAPrivateKey) keyPair.getPrivate();
        rsaPubKey = (RSAPublicKey) keyPair.getPublic();
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new RsaSignatureApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        apdu.setIncomingAndReceive();

        switch (buf[ISO7816.OFFSET_INS]) {
            case INS_SIGN:
                rsaSign(apdu);
                break;

            case INS_VERIFY:
                rsaVerify(apdu, false);
                break;

            case INS_TAMPER_VERIFY:
                rsaVerify(apdu, true);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void rsaSign(APDU apdu) {
        rsaSig.init(rsaPrivKey, Signature.MODE_SIGN);
        rsaSig.update(s1, (short) 0, (short) s1.length);
        rsaSig.update(s2, (short) 0, (short) s2.length);
        rsaSig.sign(s3, (short) 0, (short) s3.length, sigBuffer, (short) 0);

        apdu.setOutgoing();
        apdu.setOutgoingLength(sigLen);
        apdu.sendBytesLong(sigBuffer, (short) 0, sigLen);
    }

    private void rsaVerify(APDU apdu, boolean tamperData) {
        byte[] buf = apdu.getBuffer();
        rsaSig.init(rsaPubKey, Signature.MODE_VERIFY);
        rsaSig.update(s1, (short) 0, (short) s1.length);
        rsaSig.update(s2, (short) 0, (short) s2.length);

        byte originalFirst = s3[0];
        if (tamperData) {
            s3[0] = (byte) (originalFirst ^ 0xFF); // Giả lập dữ liệu bị sửa đổi
        }
        boolean ret = rsaSig.verify(s3, (short) 0, (short) s3.length, sigBuffer, (short) 0, sigLen);
        if (tamperData) {
            s3[0] = originalFirst;
        }

        buf[0] = ret ? (byte) 0x01 : (byte) 0x00;
        apdu.setOutgoingAndSend((short) 0, (short) 1);
    }
}
