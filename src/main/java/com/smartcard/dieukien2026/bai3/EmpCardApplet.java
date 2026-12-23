package com.smartcard.dieukien2026.bai3;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI ĐIỀU KIỆN 2026-2027 - BÀI 3:
 * Applet lưu thông tin nhân viên với tham số cài đặt mặc định:
 * - AID: ['E','M','P','C','A','R','D','0','1'] = "454D50434152443031"
 * - ID nhân viên mặc định: "CT070263" (8 byte) truyền qua install()
 *
 * Chức năng:
 * - INS 0x10: Nhập thông tin nhân viên (maNV#hoTen#phongBan#ngayVaoLam)
 * - INS 0x20: Menu in thông tin theo P1:
 *   + P1 = 0x01 (Case 1): In mã nhân viên
 *   + P1 = 0x02 (Case 2): In họ tên
 *   + P1 = 0x03 (Case 3): In phòng ban
 *   + P1 = 0x04 (Case 4): In toàn bộ thông tin
 */
public class EmpCardApplet extends Applet {

    public static final String AID_HEX = "454D50434152443031"; // "EMPCARD01"
    public static final byte CLA_DEFAULT = (byte) 0x00;

    public static final byte INS_SET_INFO = (byte) 0x10;
    public static final byte INS_GET_INFO = (byte) 0x20;

    public static final byte CASE_MA_NV = (byte) 0x01;
    public static final byte CASE_HO_TEN = (byte) 0x02;
    public static final byte CASE_PHONG_BAN = (byte) 0x03;
    public static final byte CASE_ALL = (byte) 0x04;

    private static final byte DELIMITER = (byte) '#';
    private static final byte DEFAULT_ID_LEN = 8;

    private byte[] defaultEmpId;
    private byte[] infoBuffer;
    private short infoLen;
    private short[] fieldOffsets;
    private short[] fieldLengths;
    private short fieldCount;

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new EmpCardApplet(bArray, bOffset, bLength);
    }

    private EmpCardApplet(byte[] bArray, short bOffset, byte bLength) {
        defaultEmpId = new byte[DEFAULT_ID_LEN];
        infoBuffer = new byte[160];
        infoLen = 0;
        fieldOffsets = new short[4];
        fieldLengths = new short[4];
        fieldCount = 0;

        if (bArray == null || bLength == 0 || bOffset >= (short) bArray.length) {
            register();
            setDefaultEmpId();
            return;
        }

        byte iLen = bArray[bOffset];
        if (iLen == 0) {
            register();
        } else {
            register(bArray, (short) (bOffset + 1), iLen);
        }

        bOffset = (short) (bOffset + iLen + 1);
        byte cLen = bArray[bOffset];
        bOffset = (short) (bOffset + cLen + 1);
        byte aLen = bArray[bOffset];
        bOffset = (short) (bOffset + 1);

        if (aLen >= DEFAULT_ID_LEN) {
            Util.arrayCopyNonAtomic(bArray, bOffset, defaultEmpId, (short) 0, DEFAULT_ID_LEN);
        } else {
            setDefaultEmpId();
        }
    }

    private void setDefaultEmpId() {
        byte[] id = { 'C', 'T', '0', '7', '0', '2', '6', '3' };
        Util.arrayCopyNonAtomic(id, (short) 0, defaultEmpId, (short) 0, DEFAULT_ID_LEN);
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
            case INS_SET_INFO:
                saveEmployeeInfo(apdu);
                break;

            case INS_GET_INFO:
                printByMenu(apdu, buf[ISO7816.OFFSET_P1]);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void saveEmployeeInfo(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();
        if (bytesRead == 0 || bytesRead > (short) infoBuffer.length) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }

        Util.arrayCopyNonAtomic(buf, ISO7816.OFFSET_CDATA, infoBuffer, (short) 0, bytesRead);
        infoLen = bytesRead;

        fieldCount = 0;
        short start = 0;
        for (short i = 0; i < infoLen; i++) {
            if (infoBuffer[i] == DELIMITER && fieldCount < 4) {
                fieldOffsets[fieldCount] = start;
                fieldLengths[fieldCount] = (short) (i - start);
                fieldCount++;
                start = (short) (i + 1);
            }
        }
        if (fieldCount < 4 && start <= infoLen) {
            fieldOffsets[fieldCount] = start;
            fieldLengths[fieldCount] = (short) (infoLen - start);
            fieldCount++;
        }
    }

    private void printByMenu(APDU apdu, byte menuCase) {
        byte[] buf = apdu.getBuffer();

        if (menuCase == CASE_ALL) {
            if (infoLen == 0) {
                ISOException.throwIt(ISO7816.SW_DATA_INVALID);
            }
            Util.arrayCopyNonAtomic(infoBuffer, (short) 0, buf, (short) 0, infoLen);
            apdu.setOutgoingAndSend((short) 0, infoLen);
            return;
        }

        // Case 1: In mã nhân viên (nếu chưa nhập chuỗi thì trả về defaultEmpId từ install)
        if (menuCase == CASE_MA_NV && infoLen == 0) {
            Util.arrayCopyNonAtomic(defaultEmpId, (short) 0, buf, (short) 0, DEFAULT_ID_LEN);
            apdu.setOutgoingAndSend((short) 0, DEFAULT_ID_LEN);
            return;
        }

        short idx = (short) (menuCase - 1);
        if (idx >= 0 && idx < fieldCount) {
            short off = fieldOffsets[idx];
            short len = fieldLengths[idx];
            Util.arrayCopyNonAtomic(infoBuffer, off, buf, (short) 0, len);
            apdu.setOutgoingAndSend((short) 0, len);
        } else {
            ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
        }
    }
}
