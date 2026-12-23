package com.smartcard.lab6.bai5;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.security.RandomData;

/**
 * BÀI THỰC HÀNH SỐ 6 - MỤC 6.4 (Applet5_Random):
 * Tạo dữ liệu ngẫu nhiên sử dụng RandomData.ALG_PSEUDO_RANDOM.
 *
 * AID mặc định theo tài liệu: 11 22 33 44 55 06 05 ("11223344550605")
 * - INS 0x00 (INS_RANDOM): Thiết lập mầm seed = {0x01, 0x02, 0x03} và sinh 10 byte ngẫu nhiên.
 */
public class RandomDataApplet extends Applet {

    public static final String AID_HEX = "11223344550605";
    public static final byte INS_RANDOM = (byte) 0x00;

    private byte[] seed;
    private RandomData ranData;

    protected RandomDataApplet() {
        seed = new byte[] { 0x01, 0x02, 0x03 };
        ranData = RandomData.getInstance(RandomData.ALG_PSEUDO_RANDOM);
        ranData.setSeed(seed, (short) 0, (short) seed.length);
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new RandomDataApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        apdu.setIncomingAndReceive();

        switch (buf[ISO7816.OFFSET_INS]) {
            case INS_RANDOM:
                short ranLen = (buf[ISO7816.OFFSET_P1] > 0 && buf[ISO7816.OFFSET_P1] <= 32 && buf[ISO7816.OFFSET_P1] != 0x01)
                        ? (short) (buf[ISO7816.OFFSET_P1] & 0xFF)
                        : (short) 10;
                ranData.generateData(buf, (short) 0, ranLen);
                apdu.setOutgoingAndSend((short) 0, ranLen);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}
