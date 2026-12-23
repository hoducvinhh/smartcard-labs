package com.smartcard.lab1.bai4;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 1 - BÀI 4:
 * Tạo Applet nhập một chuỗi thông tin gồm: mã sinh viên, họ tên sinh viên, ngày sinh, quê quán
 * (ngăn cách bởi dấu '#': MSV#HoTen#NgaySinh#QueQuan) và in ra thông tin đã nhập
 * (In riêng lẻ từng trường thông tin và in cả chuỗi).
 *
 * - AID: F000000104
 * - INS 0x10 (INS_SET_DATA): Lưu chuỗi vào thẻ và lập chỉ mục 4 trường.
 * - INS 0x20 (INS_GET_DATA): Đọc thông tin theo tham số P1:
 *   + P1 = 0x00: In cả chuỗi
 *   + P1 = 0x01: In riêng Mã sinh viên
 *   + P1 = 0x02: In riêng Họ tên sinh viên
 *   + P1 = 0x03: In riêng Ngày sinh
 *   + P1 = 0x04: In riêng Quê quán
 */
public class StudentStringLab1Applet extends Applet {

    public static final String AID_HEX = "F000000104";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    public static final byte INS_SET_DATA = (byte) 0x10;
    public static final byte INS_GET_DATA = (byte) 0x20;

    public static final byte OPT_ALL = (byte) 0x00;
    public static final byte OPT_MSV = (byte) 0x01;
    public static final byte OPT_NAME = (byte) 0x02;
    public static final byte OPT_DOB = (byte) 0x03;
    public static final byte OPT_HOMETOWN = (byte) 0x04;

    private static final byte DELIMITER = (byte) '#';

    private byte[] dataBuffer;
    private short dataLen;
    private short[] fieldOffsets;
    private short[] fieldLengths;
    private short fieldCount;

    protected StudentStringLab1Applet() {
        dataBuffer = new byte[160];
        dataLen = 0;
        fieldOffsets = new short[4];
        fieldLengths = new short[4];
        fieldCount = 0;
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new StudentStringLab1Applet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buffer = apdu.getBuffer();
        byte cla = buffer[ISO7816.OFFSET_CLA];
        byte ins = buffer[ISO7816.OFFSET_INS];
        byte p1 = buffer[ISO7816.OFFSET_P1];

        if (cla != CLA_DEFAULT && cla != (byte) 0x80) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }

        switch (ins) {
            case INS_SET_DATA:
                saveAndParseString(apdu);
                break;

            case INS_GET_DATA:
                handleGetData(apdu, p1);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void saveAndParseString(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();

        if (bytesRead == 0 || bytesRead > (short) dataBuffer.length) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }

        Util.arrayCopyNonAtomic(buffer, ISO7816.OFFSET_CDATA, dataBuffer, (short) 0, bytesRead);
        dataLen = bytesRead;

        fieldCount = 0;
        short currentStart = 0;

        for (short i = 0; i < dataLen; i++) {
            if (dataBuffer[i] == DELIMITER) {
                if (fieldCount < 4) {
                    fieldOffsets[fieldCount] = currentStart;
                    fieldLengths[fieldCount] = (short) (i - currentStart);
                    fieldCount++;
                    currentStart = (short) (i + 1);
                }
            }
        }

        if (fieldCount < 4 && currentStart <= dataLen) {
            fieldOffsets[fieldCount] = currentStart;
            fieldLengths[fieldCount] = (short) (dataLen - currentStart);
            fieldCount++;
        }
    }

    private void handleGetData(APDU apdu, byte option) {
        if (dataLen == 0) {
            ISOException.throwIt(ISO7816.SW_DATA_INVALID);
        }

        byte[] buffer = apdu.getBuffer();
        if (option == OPT_ALL) {
            Util.arrayCopyNonAtomic(dataBuffer, (short) 0, buffer, (short) 0, dataLen);
            apdu.setOutgoingAndSend((short) 0, dataLen);
            return;
        }

        short fieldIdx = (short) (option - 1);
        if (fieldIdx >= 0 && fieldIdx < fieldCount) {
            short offset = fieldOffsets[fieldIdx];
            short length = fieldLengths[fieldIdx];
            Util.arrayCopyNonAtomic(dataBuffer, offset, buffer, (short) 0, length);
            apdu.setOutgoingAndSend((short) 0, length);
        } else {
            ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
        }
    }
}
