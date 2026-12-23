package com.smartcard.dieukien2026.bai1;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI ĐIỀU KIỆN 2026-2027 - BÀI 1:
 * Applet nhận chuỗi thông tin nhân viên (maNV#hoTen#phongBan#ngayVaoLam)
 * từ máy chủ gửi xuống, rồi gửi trả lại đúng chuỗi đó cho máy chủ.
 * - AID: F000002601
 * - CLA: 0x00, INS: 0x01 (INS_ECHO_INFO)
 */
public class EmployeeEchoApplet extends Applet {

    public static final String AID_HEX = "F000002601";
    public static final byte CLA_DEFAULT = (byte) 0x00;
    public static final byte INS_ECHO_INFO = (byte) 0x01;

    private byte[] echoBuffer;

    protected EmployeeEchoApplet() {
        echoBuffer = new byte[160];
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new EmployeeEchoApplet();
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

        if (buf[ISO7816.OFFSET_INS] == INS_ECHO_INFO) {
            short bytesRead = apdu.setIncomingAndReceive();
            if (bytesRead == 0 || bytesRead > (short) echoBuffer.length) {
                ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
            }
            Util.arrayCopyNonAtomic(buf, ISO7816.OFFSET_CDATA, echoBuffer, (short) 0, bytesRead);
            Util.arrayCopyNonAtomic(echoBuffer, (short) 0, buf, (short) 0, bytesRead);
            apdu.setOutgoingAndSend((short) 0, bytesRead);
        } else {
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}
