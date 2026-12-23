package com.smartcard.lab5.masterPack;

import javacard.framework.AID;
import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Shareable;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 5 - APPLET CHỦ (MASTER / SERVER APPLET)
 * Cung cấp đối tượng giao diện có thể chia sẻ (SIO) thông qua MasterInterface.
 *
 * AID mặc định theo tài liệu: 11 22 33 44 55 05 00 00 ("1122334455050000")
 */
public class MasterApp extends Applet implements MasterInterface {

    public static final String AID_HEX = "1122334455050000";
    public static final byte[] SERVER_AID_BYTES = {
        0x11, 0x22, 0x33, 0x44, 0x55, 0x05, 0x00, 0x00
    };

    private byte[] testArray;

    protected MasterApp() {
        testArray = new byte[] { 0x01, 0x02, 0x03, 0x04, 0x05 };
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new MasterApp();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        apdu.setIncomingAndReceive();

        switch (buf[ISO7816.OFFSET_INS]) {
            case (byte) 0x00:
                // Trả về testArray nếu gọi trực tiếp vào MasterApp
                short len = (short) testArray.length;
                Util.arrayCopyNonAtomic(testArray, (short) 0, buf, (short) 0, len);
                apdu.setOutgoingAndSend((short) 0, len);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    /**
     * JCRE gọi hàm này khi có Applet khách yêu cầu SIO thông qua JCSystem.getAppletShareableInterfaceObject.
     * Chỉ cấp SIO nếu tham số xác thực parameter == 0x00.
     */
    @Override
    public Shareable getShareableInterfaceObject(AID clientAID, byte parameter) {
        if (parameter != (byte) 0x00) {
            return null;
        }
        return this;
    }

    @Override
    public short getArray(byte[] buf) {
        // Kiểm tra quy tắc Java Card Applet Firewall (mục 5.5):
        // Chỉ cho phép ghi vào mảng toàn cục (Global APDU buffer), chặn mảng cục bộ của bối cảnh khác.
        if (buf != APDU.getCurrentAPDUBuffer()) {
            throw new SecurityException("Applet Firewall: Khong duoc phep truy cap mang thuoc boi canh khac!");
        }
        short len = (short) testArray.length;
        Util.arrayCopyNonAtomic(testArray, (short) 0, buf, (short) 0, len);
        return len;
    }

    @Override
    public byte tinhDiem(byte diemToan, byte diemVan) {
        return (byte) (((6 * (diemToan & 0xFF)) + (4 * (diemVan & 0xFF))) / 10);
    }
}
