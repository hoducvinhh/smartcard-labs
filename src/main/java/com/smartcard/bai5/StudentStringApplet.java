package com.smartcard.bai5;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI 5: Applet nhận một chuỗi tổng hợp (MSV#HoTen#NgaySinh#QueQuan),
 * lưu trên thẻ và in tách riêng lẻ từng thông tin hoặc in cả chuỗi.
 */
public class StudentStringApplet extends Applet {

    public static final String AID_HEX = "F000000005";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    // Lệnh lưu chuỗi tổng hợp xuống thẻ
    public static final byte INS_SET_DATA = (byte) 0x10;

    // Lệnh đọc thông tin (phân biệt qua P1)
    public static final byte INS_GET_DATA = (byte) 0x20;

    public static final byte OPT_ALL      = (byte) 0x00; // In cả chuỗi
    public static final byte OPT_MSV      = (byte) 0x01; // In riêng Mã SV
    public static final byte OPT_NAME     = (byte) 0x02; // In riêng Họ tên
    public static final byte OPT_DOB      = (byte) 0x03; // In riêng Ngày sinh
    public static final byte OPT_HOMETOWN = (byte) 0x04; // In riêng Quê quán

    public static final byte DELIMITER = (byte) '#';

    private byte[] dataBuffer;
    private short dataLen;

    // Mảng chỉ mục và độ dài của 4 trường (0: MSV, 1: Name, 2: DOB, 3: Hometown)
    private short[] fieldOffsets;
    private short[] fieldLengths;
    private short fieldCount;

    protected StudentStringApplet() {
        dataBuffer = new byte[160];
        dataLen = 0;
        fieldOffsets = new short[4];
        fieldLengths = new short[4];
        fieldCount = 0;
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new StudentStringApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buffer = apdu.getBuffer();
        byte cla = buffer[ISO7816.OFFSET_CLA];
        byte ins = buffer[ISO7816.OFFSET_INS];
        byte p1  = buffer[ISO7816.OFFSET_P1];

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

        if (bytesRead > (short) dataBuffer.length) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }

        Util.arrayCopyNonAtomic(buffer, ISO7816.OFFSET_CDATA, dataBuffer, (short) 0, bytesRead);
        dataLen = bytesRead;

        // Quét chuỗi tìm ký tự phân cách '#' để lập chỉ mục các trường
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

        // Trường cuối cùng (Quê quán)
        if (fieldCount < 4 && currentStart <= dataLen) {
            fieldOffsets[fieldCount] = currentStart;
            fieldLengths[fieldCount] = (short) (dataLen - currentStart);
            fieldCount++;
        }
    }

    private void handleGetData(APDU apdu, byte option) {
        byte[] buffer = apdu.getBuffer();

        if (option == OPT_ALL) {
            // In toàn bộ chuỗi ban đầu
            Util.arrayCopyNonAtomic(dataBuffer, (short) 0, buffer, (short) 0, dataLen);
            apdu.setOutgoingAndSend((short) 0, dataLen);
            return;
        }

        // In từng trường riêng lẻ: 1 -> index 0 (MSV), 2 -> index 1 (Name), v.v.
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
