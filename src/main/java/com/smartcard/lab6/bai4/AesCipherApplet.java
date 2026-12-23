package com.smartcard.lab6.bai4;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;
import javacard.security.AESKey;
import javacard.security.KeyBuilder;
import javacardx.crypto.Cipher;

/**
 * BÀI THỰC HÀNH SỐ 6 - MỤC 6.3 (Applet4_Cipher):
 * Mã hóa và giải mã đối xứng sử dụng thuật toán AES-128 ECB (NOPAD).
 *
 * AID mặc định theo tài liệu: 11 22 33 44 55 06 04 ("11223344550604")
 * - Khóa aesKey (16 byte): [00 01 02 ... 0F]
 * - Dữ liệu mẫu in (16 byte): [01 02 03 ... 10]
 * - INS 0x00 (INS_ENCRYPT): Mã hóa `in` -> `encBuffer` -> trả về 16 byte bản mã
 *   (theo tài liệu: 08 92 08 56 05 BE 8F 34 9F 58 4A F9 93 DF 11 F8)
 * - INS 0x01 (INS_DECRYPT): Giải mã `encBuffer` -> `decBuffer` -> trả về 16 byte bản rõ gốc.
 */
public class AesCipherApplet extends Applet {

    public static final String AID_HEX = "11223344550604";

    public static final byte INS_ENCRYPT = (byte) 0x00;
    public static final byte INS_DECRYPT = (byte) 0x01;

    private byte[] in;
    private byte[] encBuffer;
    private byte[] decBuffer;
    private byte[] keyData;
    private AESKey aesKey;
    private Cipher cipher;
    private short keyLen;

    protected AesCipherApplet() {
        keyLen = (short) (KeyBuilder.LENGTH_AES_128 / 8); // 16 byte
        in = new byte[keyLen];
        encBuffer = new byte[keyLen];
        decBuffer = new byte[keyLen];
        keyData = new byte[keyLen];

        for (byte i = 0; i < (byte) keyLen; i++) {
            keyData[i] = i;
            in[i] = (byte) (i + 1);
        }

        cipher = Cipher.getInstance(Cipher.ALG_AES_BLOCK_128_ECB_NOPAD, false);
        aesKey = (AESKey) KeyBuilder.buildKey(KeyBuilder.TYPE_AES, KeyBuilder.LENGTH_AES_128, false);
        aesKey.setKey(keyData, (short) 0);
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new AesCipherApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();

        switch (buf[ISO7816.OFFSET_INS]) {
            case INS_ENCRYPT:
                if (bytesRead == keyLen) {
                    // Cho phép thử nghiệm mã hóa 16 byte bản rõ gửi từ Host
                    Util.arrayCopyNonAtomic(buf, ISO7816.OFFSET_CDATA, in, (short) 0, keyLen);
                }
                encrypt(apdu);
                break;

            case INS_DECRYPT:
                decrypt(apdu);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void encrypt(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        cipher.init(aesKey, Cipher.MODE_ENCRYPT);
        cipher.doFinal(in, (short) 0, keyLen, encBuffer, (short) 0);
        Util.arrayCopyNonAtomic(encBuffer, (short) 0, buf, (short) 0, keyLen);
        apdu.setOutgoingAndSend((short) 0, keyLen);
    }

    private void decrypt(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        cipher.init(aesKey, Cipher.MODE_DECRYPT);
        cipher.doFinal(encBuffer, (short) 0, keyLen, decBuffer, (short) 0);
        Util.arrayCopyNonAtomic(decBuffer, (short) 0, buf, (short) 0, keyLen);
        apdu.setOutgoingAndSend((short) 0, keyLen);
    }
}
