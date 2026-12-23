package com.smartcard.dieukien2026.bai4;

import javacard.framework.AID;
import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Shareable;

/**
 * BÀI ĐIỀU KIỆN 2026-2027 - BÀI 4 (APPLET MÁY CHỦ / SERVER):
 * Chứa danh sách điểm danh nhân viên và cung cấp phương thức xemLuong(byte maNV) qua SIO.
 * - AID: F00000260400
 */
public class ServerAttendanceApplet extends Applet implements SalaryShareable {

    public static final String AID_HEX = "F00000260400";
    public static final byte[] SERVER_AID_BYTES = {
        (byte) 0xF0, 0x00, 0x00, 0x26, 0x04, 0x00
    };

    // Danh sách mã nhân viên, số ngày điểm danh và mức lương (triệu VNĐ)
    private byte[] empIds;
    private byte[] attendanceDays;
    private byte[] salaries;

    protected ServerAttendanceApplet() {
        empIds = new byte[] { (byte) 0x01, (byte) 0x02, (byte) 0x03, (byte) 0x63 }; // 0x63 (99) đại diện CT070263
        attendanceDays = new byte[] { (byte) 22, (byte) 24, (byte) 20, (byte) 26 };
        salaries = new byte[] { (byte) 15, (byte) 18, (byte) 12, (byte) 25 };
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new ServerAttendanceApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }
        byte[] buf = apdu.getBuffer();
        if (buf[ISO7816.OFFSET_INS] == (byte) 0x01) {
            byte p1 = buf[ISO7816.OFFSET_P1];
            for (short i = 0; i < (short) empIds.length; i++) {
                if (empIds[i] == p1) {
                    buf[0] = attendanceDays[i];
                    apdu.setOutgoingAndSend((short) 0, (short) 1);
                    return;
                }
            }
            ISOException.throwIt(ISO7816.SW_RECORD_NOT_FOUND);
        } else {
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    @Override
    public Shareable getShareableInterfaceObject(AID clientAID, byte parameter) {
        if (parameter != (byte) 0x00) {
            return null;
        }
        return this;
    }

    @Override
    public byte xemLuong(byte maNV) {
        for (short i = 0; i < (short) empIds.length; i++) {
            if (empIds[i] == maNV) {
                return salaries[i];
            }
        }
        return (byte) -1; // Không tìm thấy nhân viên
    }
}
