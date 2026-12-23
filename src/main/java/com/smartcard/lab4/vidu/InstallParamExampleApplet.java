package com.smartcard.lab4.vidu;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 4 - VÍ DỤ MỤC 4.4 (Applet2):
 * Minh họa xử lý các tham số cài đặt trong phương thức install(bArray, bOffset, bLength)
 * theo chuẩn định dạng Java Card 2.1.2+:
 *   [Li][AID (Li bytes)][Lc][Control (Lc bytes)][La][Applet Data (La bytes)]
 *
 * Tham số mặc định theo tài liệu:
 * - AID: "DIEM_THI" (44 49 45 4D 5F 54 48 49)
 * - ID sinh viên (4 byte): "SV01" (53 56 30 31)
 * - Số môn thi (1 byte): 0x09 (9)
 */
public class InstallParamExampleApplet extends Applet {

    public static final String AID_HEX = "4449454D5F544849"; // "DIEM_THI"
    public static final byte SV_ID_LENGTH = (byte) 0x04;
    public static final byte INS_GET_INFO = (byte) 0x00;

    private byte[] sinhVien;
    private byte soLuongMonThi;

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new InstallParamExampleApplet(bArray, bOffset, bLength);
    }

    private InstallParamExampleApplet(byte[] bArray, short bOffset, byte bLength) {
        sinhVien = new byte[SV_ID_LENGTH];

        // Trường hợp không truyền tham số cài đặt (mảng rỗng)
        if (bArray == null || bLength == 0 || bOffset >= (short) bArray.length) {
            register();
            setDefaultStudentData();
            return;
        }

        // 1. Đọc AID của Applet từ tham số cài đặt
        byte iLen = bArray[bOffset];
        if (iLen == 0) {
            register();
        } else {
            register(bArray, (short) (bOffset + 1), iLen);
        }

        // 2. Bỏ qua thông tin điều khiển (Control Info)
        bOffset = (short) (bOffset + iLen + 1);
        byte cLen = bArray[bOffset];
        bOffset = (short) (bOffset + cLen + 1);

        // 3. Đọc dữ liệu khởi tạo Applet (Applet Data)
        byte aLen = bArray[bOffset];
        bOffset = (short) (bOffset + 1);

        if (aLen >= (short) (SV_ID_LENGTH + 1)) {
            Util.arrayCopyNonAtomic(bArray, bOffset, sinhVien, (short) 0, SV_ID_LENGTH);
            bOffset = (short) (bOffset + SV_ID_LENGTH);
            soLuongMonThi = bArray[bOffset];
        } else {
            setDefaultStudentData();
        }
    }

    private void setDefaultStudentData() {
        sinhVien[0] = 'S';
        sinhVien[1] = 'V';
        sinhVien[2] = '0';
        sinhVien[3] = '1';
        soLuongMonThi = (byte) 0x08;
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        switch (buf[ISO7816.OFFSET_INS]) {
            case INS_GET_INFO:
                // In ra 4 byte ID sinh viên + 1 byte số lượng môn thi
                apdu.setOutgoing();
                apdu.setOutgoingLength((short) 5);
                apdu.sendBytesLong(sinhVien, (short) 0, SV_ID_LENGTH);
                buf[0] = soLuongMonThi;
                apdu.sendBytes((short) 0, (short) 1);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}
