package com.smartcard.lab4.baitap;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 4 - BÀI TẬP MỤC 4.5:
 * Applet lưu điểm thi sinh viên với tham số cài đặt mặc định:
 * - AID: "DIEM_THI" (44 49 45 4D 5F 54 48 49)
 * - ID sinh viên (4 byte): "SV01" (53 56 30 31)
 * - Số môn thi (1 byte): 0x09 (9)
 *
 * Cấu trúc mảng diemThi: [ID môn 1, Điểm 1, ID môn 2, Điểm 2, ...] (mỗi môn 2 byte liên tiếp).
 * Ràng buộc:
 * - ID môn học KHÔNG được trùng nhau (trùng ném SW_WRONG_DATA: 0x6A80).
 * - Số môn nhập vào KHÔNG được vượt quá soLuongMonThi (quá ném SW_FILE_FULL: 0x6A84).
 * - Sau mỗi lần Nhập điểm, Sửa điểm và Xóa điểm đều tự động trả về toàn bộ danh sách điểm thi.
 *
 * Bảng lệnh INS:
 * - INS 0x00: Đọc thông tin SV (4 byte ID + 1 byte số môn tối đa + 1 byte số môn đã nhập)
 * - INS 0x01: Nhập điểm (Data 2 byte [monId, diem] hoặc P1=monId, P2=diem) -> In điểm
 * - INS 0x02: In tất cả điểm thi đã nhập
 * - INS 0x03: Sửa điểm  (Data 2 byte [monId, diemMoi] hoặc P1=monId, P2=diemMoi) -> In điểm
 * - INS 0x04: Xóa điểm  (Data 1 byte [monId] hoặc P1=monId) -> In điểm
 */
public class StudentGradeApplet extends Applet {

    public static final String AID_HEX = "4449454D5F544849"; // "DIEM_THI"
    public static final byte CLA_DEFAULT = (byte) 0x00;
    public static final byte SV_ID_LENGTH = (byte) 0x04;
    public static final byte DEFAULT_MAX_SUBJECTS = (byte) 0x09;

    public static final byte INS_GET_INFO = (byte) 0x00;
    public static final byte INS_NHAP_DIEM = (byte) 0x01;
    public static final byte INS_IN_DIEM = (byte) 0x02;
    public static final byte INS_SUA_DIEM = (byte) 0x03;
    public static final byte INS_XOA_DIEM = (byte) 0x04;

    private byte[] sinhVien;
    private byte soLuongMonThi;
    private byte[] diemThi;
    private byte soMonDaNhap;

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new StudentGradeApplet(bArray, bOffset, bLength);
    }

    private StudentGradeApplet(byte[] bArray, short bOffset, byte bLength) {
        sinhVien = new byte[SV_ID_LENGTH];
        soMonDaNhap = 0;

        if (bArray == null || bLength == 0 || bOffset >= (short) bArray.length) {
            register();
            initDefaults();
        } else {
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

            if (aLen >= (short) (SV_ID_LENGTH + 1)) {
                Util.arrayCopyNonAtomic(bArray, bOffset, sinhVien, (short) 0, SV_ID_LENGTH);
                soLuongMonThi = bArray[(short) (bOffset + SV_ID_LENGTH)];
            } else {
                initDefaults();
            }
        }

        if (soLuongMonThi <= 0) {
            soLuongMonThi = DEFAULT_MAX_SUBJECTS;
        }
        // Cấp phát mảng lưu cặp [ID môn, điểm] tương ứng tối đa soLuongMonThi môn
        diemThi = new byte[(short) (soLuongMonThi * 2)];
    }

    private void initDefaults() {
        sinhVien[0] = 'S';
        sinhVien[1] = 'V';
        sinhVien[2] = '0';
        sinhVien[3] = '1';
        soLuongMonThi = DEFAULT_MAX_SUBJECTS;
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
            case INS_GET_INFO:
                sendStudentInfo(apdu);
                break;

            case INS_NHAP_DIEM:
                nhapDiem(apdu);
                inDiem(apdu);
                break;

            case INS_IN_DIEM:
                inDiem(apdu);
                break;

            case INS_SUA_DIEM:
                suaDiem(apdu);
                inDiem(apdu);
                break;

            case INS_XOA_DIEM:
                xoaDiem(apdu);
                inDiem(apdu);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void sendStudentInfo(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        Util.arrayCopyNonAtomic(sinhVien, (short) 0, buf, (short) 0, SV_ID_LENGTH);
        buf[4] = soLuongMonThi;
        buf[5] = soMonDaNhap;
        apdu.setOutgoingAndSend((short) 0, (short) 6);
    }

    /**
     * Đọc 2 byte [monId, diem] từ CData (nếu Lc >= 2) hoặc từ P1, P2.
     */
    private void nhapDiem(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();

        byte monId;
        byte diem;
        if (bytesRead >= 2) {
            monId = buf[ISO7816.OFFSET_CDATA];
            diem = buf[(short) (ISO7816.OFFSET_CDATA + 1)];
        } else {
            monId = buf[ISO7816.OFFSET_P1];
            diem = buf[ISO7816.OFFSET_P2];
        }

        // Kiểm tra vượt quá số lượng môn thi cho phép
        if (soMonDaNhap >= soLuongMonThi) {
            ISOException.throwIt(ISO7816.SW_FILE_FULL);
        }

        // Kiểm tra ID môn học không được trùng nhau
        if (findSubjectIndex(monId) != (short) -1) {
            ISOException.throwIt(ISO7816.SW_WRONG_DATA);
        }

        short writePos = (short) (soMonDaNhap * 2);
        diemThi[writePos] = monId;
        diemThi[(short) (writePos + 1)] = diem;
        soMonDaNhap++;
    }

    /**
     * Sửa điểm của một môn học đã có trong mảng diemThi.
     */
    private void suaDiem(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();

        byte monId;
        byte diemMoi;
        if (bytesRead >= 2) {
            monId = buf[ISO7816.OFFSET_CDATA];
            diemMoi = buf[(short) (ISO7816.OFFSET_CDATA + 1)];
        } else {
            monId = buf[ISO7816.OFFSET_P1];
            diemMoi = buf[ISO7816.OFFSET_P2];
        }

        short idx = findSubjectIndex(monId);
        if (idx == (short) -1) {
            ISOException.throwIt(ISO7816.SW_RECORD_NOT_FOUND);
        }

        diemThi[(short) (idx + 1)] = diemMoi;
    }

    /**
     * Xóa môn học và điểm tương ứng khỏi mảng diemThi, dồn các phần tử phía sau lên.
     */
    private void xoaDiem(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();

        byte monId = (bytesRead >= 1) ? buf[ISO7816.OFFSET_CDATA] : buf[ISO7816.OFFSET_P1];

        short idx = findSubjectIndex(monId);
        if (idx == (short) -1) {
            ISOException.throwIt(ISO7816.SW_RECORD_NOT_FOUND);
        }

        short totalBytes = (short) (soMonDaNhap * 2);
        short tailBytes = (short) (totalBytes - (idx + 2));
        if (tailBytes > 0) {
            Util.arrayCopyNonAtomic(diemThi, (short) (idx + 2), diemThi, idx, tailBytes);
        }

        // Xóa sạch 2 byte cuối cùng vừa dồn xong
        diemThi[(short) (totalBytes - 2)] = 0;
        diemThi[(short) (totalBytes - 1)] = 0;
        soMonDaNhap--;
    }

    /**
     * In toàn bộ các cặp [ID môn, Điểm] hiện có trong diemThi.
     */
    private void inDiem(APDU apdu) {
        short len = (short) (soMonDaNhap * 2);
        apdu.setOutgoing();
        apdu.setOutgoingLength(len);
        if (len > 0) {
            apdu.sendBytesLong(diemThi, (short) 0, len);
        }
    }

    /**
     * Tìm vị trí byte bắt đầu (chỉ số chẵn) của monId trong diemThi; trả về -1 nếu không có.
     */
    private short findSubjectIndex(byte monId) {
        for (short i = 0; i < (short) (soMonDaNhap * 2); i += 2) {
            if (diemThi[i] == monId) {
                return i;
            }
        }
        return (short) -1;
    }
}
