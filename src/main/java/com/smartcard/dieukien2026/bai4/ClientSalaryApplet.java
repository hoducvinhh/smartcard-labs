package com.smartcard.dieukien2026.bai4;

import javacard.framework.AID;
import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.JCSystem;

/**
 * BÀI ĐIỀU KIỆN 2026-2027 - BÀI 4 (APPLET KHÁCH / CLIENT):
 * - AID: F00000260401
 * - Quy ước APDU:
 *   + CLA: 0x00
 *   + INS: 0x10 (INS_XEM_LUONG)
 *   + P1 : Mã nhân viên cần tra cứu (ví dụ 0x01, 0x02, 0x03, 0x63)
 *   + P2 : 0x00
 * - Nếu mã nhân viên không tồn tại -> trả về SW lỗi 0x6A83 (SW_RECORD_NOT_FOUND).
 */
public class ClientSalaryApplet extends Applet {

    public static final String AID_HEX = "F00000260401";
    public static final byte CLA_DEFAULT = (byte) 0x00;
    public static final byte INS_XEM_LUONG = (byte) 0x10;

    protected ClientSalaryApplet() {
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new ClientSalaryApplet();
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

        if (buf[ISO7816.OFFSET_INS] == INS_XEM_LUONG) {
            byte maNV = buf[ISO7816.OFFSET_P1];

            AID serverAID = JCSystem.lookupAID(
                    ServerAttendanceApplet.SERVER_AID_BYTES,
                    (short) 0,
                    (byte) ServerAttendanceApplet.SERVER_AID_BYTES.length);
            if (serverAID == null) {
                ISOException.throwIt(ISO7816.SW_FILE_NOT_FOUND);
            }

            SalaryShareable sio = (SalaryShareable) JCSystem.getAppletShareableInterfaceObject(serverAID, (byte) 0x00);
            if (sio == null) {
                ISOException.throwIt(ISO7816.SW_SECURITY_STATUS_NOT_SATISFIED);
            }

            byte luong = sio.xemLuong(maNV);
            if (luong == (byte) -1) {
                // Mã nhân viên không tồn tại -> ném status word lỗi 6A83
                ISOException.throwIt(ISO7816.SW_RECORD_NOT_FOUND);
            }

            buf[0] = luong;
            apdu.setOutgoingAndSend((short) 0, (short) 1);
        } else {
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}
