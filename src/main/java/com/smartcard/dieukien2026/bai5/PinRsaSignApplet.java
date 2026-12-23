package com.smartcard.dieukien2026.bai5;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.JCSystem;
import javacard.framework.Util;
import javacard.security.KeyBuilder;
import javacard.security.KeyPair;
import javacard.security.RSAPrivateKey;
import javacard.security.RSAPublicKey;
import javacard.security.Signature;

/**
 * BÀI ĐIỀU KIỆN 2026-2027 - BÀI 5:
 * Applet tích hợp 3 chức năng:
 * 1. Xác thực PIN (INS 0x20): PIN 4 chữ số (mặc định "1234"), sai tối đa 3 lần (lưu EEPROM),
 *    sai trả về 63Cx (x = số lần thử còn lại), quá 3 lần khóa thẻ (6983).
 * 2. Ký số RSA (INS 0x30): Ký dữ liệu do Host gửi xuống bằng Private Key lưu trong thẻ.
 *    Chỉ cho phép ký khi đã xác thực PIN thành công (chưa xác thực -> 6982).
 * 3. Xuất Public Key (INS 0x31): Xuất Modulus (P1=0x01) hoặc Exponent (P1=0x02) để Host tự kiểm tra chữ ký.
 *    Khóa riêng KHÔNG BAO GIỜ rời khỏi thẻ. Cặp khóa RSA-1024 sinh 1 lần duy nhất lúc install().
 */
public class PinRsaSignApplet extends Applet {

    public static final String AID_HEX = "F000002605";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    public static final byte INS_VERIFY_PIN = (byte) 0x20;
    public static final byte INS_SIGN_DATA = (byte) 0x30;
    public static final byte INS_GET_PUBLIC_KEY = (byte) 0x31;
    public static final byte INS_UNBLOCK_PIN = (byte) 0x2C;

    public static final byte MAX_WRONG_TRIES = (byte) 3;
    public static final short SW_PIN_BLOCKED = (short) 0x6983;

    // Persistent EEPROM: PIN, bộ đếm sai PIN và cặp khóa RSA sinh 1 lần duy nhất khi install()
    private byte[] pinCode;
    private byte wrongTryCounter;
    private RSAPrivateKey rsaPrivKey;
    private RSAPublicKey rsaPubKey;
    private Signature rsaSig;

    // Transient RAM: cờ trạng thái đã xác thực PIN (tự xóa về false khi Reset thẻ)
    private boolean[] pinVerified;

    protected PinRsaSignApplet() {
        pinCode = new byte[] { '1', '2', '3', '4' };
        wrongTryCounter = 0;
        pinVerified = JCSystem.makeTransientBooleanArray((short) 1, JCSystem.CLEAR_ON_RESET);

        // Sinh cặp khóa RSA-1024 một lần duy nhất trong install()
        KeyPair keyPair = new KeyPair(KeyPair.ALG_RSA, KeyBuilder.LENGTH_RSA_1024);
        keyPair.genKeyPair();
        rsaPrivKey = (RSAPrivateKey) keyPair.getPrivate();
        rsaPubKey = (RSAPublicKey) keyPair.getPublic();

        rsaSig = Signature.getInstance(Signature.ALG_RSA_SHA_PKCS1, false);
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new PinRsaSignApplet();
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
            case INS_VERIFY_PIN:
                verifyPin(apdu);
                break;

            case INS_SIGN_DATA:
                signData(apdu);
                break;

            case INS_GET_PUBLIC_KEY:
                exportPublicKey(apdu, buf[ISO7816.OFFSET_P1]);
                break;

            case INS_UNBLOCK_PIN:
                wrongTryCounter = 0;
                pinVerified[0] = false;
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void verifyPin(APDU apdu) {
        if (wrongTryCounter >= MAX_WRONG_TRIES) {
            ISOException.throwIt(SW_PIN_BLOCKED);
        }

        byte[] buf = apdu.getBuffer();
        short len = apdu.setIncomingAndReceive();

        if (len == (short) 4
                && Util.arrayCompare(buf, ISO7816.OFFSET_CDATA, pinCode, (short) 0, (short) 4) == 0) {
            wrongTryCounter = 0;
            pinVerified[0] = true;
        } else {
            pinVerified[0] = false;
            wrongTryCounter++;
            if (wrongTryCounter >= MAX_WRONG_TRIES) {
                ISOException.throwIt(SW_PIN_BLOCKED);
            }
            byte remaining = (byte) (MAX_WRONG_TRIES - wrongTryCounter);
            ISOException.throwIt((short) (0x63C0 | (remaining & 0x0F)));
        }
    }

    private void signData(APDU apdu) {
        if (!pinVerified[0]) {
            ISOException.throwIt(ISO7816.SW_SECURITY_STATUS_NOT_SATISFIED);
        }

        byte[] buf = apdu.getBuffer();
        short dataLen = apdu.setIncomingAndReceive();
        if (dataLen == 0) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }

        rsaSig.init(rsaPrivKey, Signature.MODE_SIGN);
        short sigLen = rsaSig.sign(buf, ISO7816.OFFSET_CDATA, dataLen, buf, (short) 0);
        apdu.setOutgoingAndSend((short) 0, sigLen);
    }

    private void exportPublicKey(APDU apdu, byte part) {
        byte[] buf = apdu.getBuffer();
        short len;
        if (part == (byte) 0x01) {
            len = rsaPubKey.getModulus(buf, (short) 0);
        } else if (part == (byte) 0x02) {
            len = rsaPubKey.getExponent(buf, (short) 0);
        } else {
            ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
            return;
        }
        apdu.setOutgoingAndSend((short) 0, len);
    }
}
