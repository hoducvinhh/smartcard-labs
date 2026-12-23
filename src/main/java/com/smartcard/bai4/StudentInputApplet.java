package com.smartcard.bai4;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI 4: Applet nhập thông tin từ bàn phím và gửi thông tin:
 * - Có thể gửi lệnh nhập riêng lẻ: riêng họ tên (INS 0x10) và riêng ngày sinh (INS 0x11)
 * - In ra thông tin đã nhập:
 *     Case 1 (P1=0x01 hoặc INS=0x21): In họ tên
 *     Case 2 (P1=0x02 hoặc INS=0x22): In ngày sinh
 *     Case 3 (P1=0x03 hoặc INS=0x23): In cả họ tên và ngày sinh
 */
public class StudentInputApplet extends Applet {

    public static final String AID_HEX = "F000000004";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    // Lệnh ghi thông tin xuống thẻ
    public static final byte INS_SET_NAME = (byte) 0x10;
    public static final byte INS_SET_DOB  = (byte) 0x11;

    // Lệnh đọc thông tin từ thẻ
    public static final byte INS_GET_INFO = (byte) 0x20;
    public static final byte INS_GET_NAME = (byte) 0x21;
    public static final byte INS_GET_DOB  = (byte) 0x22;
    public static final byte INS_GET_ALL  = (byte) 0x23;

    public static final byte CASE_NAME = (byte) 0x01;
    public static final byte CASE_DOB  = (byte) 0x02;
    public static final byte CASE_ALL  = (byte) 0x03;

    private static final byte[] SEPARATOR = {' ', '-', ' '};

    // Bộ nhớ lưu trên thẻ
    private byte[] nameBuffer;
    private short nameLen;
    private byte[] dobBuffer;
    private short dobLen;

    protected StudentInputApplet() {
        nameBuffer = new byte[64];
        nameLen = 0;
        dobBuffer = new byte[32];
        dobLen = 0;
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new StudentInputApplet();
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
            case INS_SET_NAME:
                saveName(apdu);
                break;

            case INS_SET_DOB:
                saveDob(apdu);
                break;

            case INS_GET_INFO:
                handleGetInfoByCase(apdu, p1);
                break;

            case INS_GET_NAME:
                sendName(apdu);
                break;

            case INS_GET_DOB:
                sendDob(apdu);
                break;

            case INS_GET_ALL:
                sendAll(apdu);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void saveName(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();
        if (bytesRead > (short) nameBuffer.length) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }
        Util.arrayCopyNonAtomic(buffer, ISO7816.OFFSET_CDATA, nameBuffer, (short) 0, bytesRead);
        nameLen = bytesRead;
    }

    private void saveDob(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();
        if (bytesRead > (short) dobBuffer.length) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }
        Util.arrayCopyNonAtomic(buffer, ISO7816.OFFSET_CDATA, dobBuffer, (short) 0, bytesRead);
        dobLen = bytesRead;
    }

    private void handleGetInfoByCase(APDU apdu, byte caseType) {
        switch (caseType) {
            case CASE_NAME:
                sendName(apdu);
                break;
            case CASE_DOB:
                sendDob(apdu);
                break;
            case CASE_ALL:
                sendAll(apdu);
                break;
            default:
                ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
        }
    }

    private void sendName(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        Util.arrayCopyNonAtomic(nameBuffer, (short) 0, buffer, (short) 0, nameLen);
        apdu.setOutgoingAndSend((short) 0, nameLen);
    }

    private void sendDob(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        Util.arrayCopyNonAtomic(dobBuffer, (short) 0, buffer, (short) 0, dobLen);
        apdu.setOutgoingAndSend((short) 0, dobLen);
    }

    private void sendAll(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        short offset = 0;

        Util.arrayCopyNonAtomic(nameBuffer, (short) 0, buffer, offset, nameLen);
        offset += nameLen;

        Util.arrayCopyNonAtomic(SEPARATOR, (short) 0, buffer, offset, (short) SEPARATOR.length);
        offset += (short) SEPARATOR.length;

        Util.arrayCopyNonAtomic(dobBuffer, (short) 0, buffer, offset, dobLen);
        offset += dobLen;

        apdu.setOutgoingAndSend((short) 0, offset);
    }
}
