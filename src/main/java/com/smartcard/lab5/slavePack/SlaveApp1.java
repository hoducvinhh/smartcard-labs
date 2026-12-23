package com.smartcard.lab5.slavePack;

import com.smartcard.lab5.masterPack.MasterApp;
import com.smartcard.lab5.masterPack.MasterInterface;
import javacard.framework.AID;
import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.JCSystem;

/**
 * BÀI THỰC HÀNH SỐ 5 - MỤC 5.5 (KỊCH BẢN 2):
 * SlaveApp1 sử dụng các trường tĩnh công khai (public static) của lớp SinhVien
 * làm tham số và nơi lưu giá trị trả về từ SIO.
 *
 * AID: 11 22 33 44 55 05 01 02 ("1122334455050102")
 * - INS 0x00: Gọi sio.tinhDiem(SinhVien.diemToan, SinhVien.diemVan) với trường static (thành công: 0x08).
 * - INS 0x01: Minh họa lỗi khi truy cập trường non-static trên đối tượng sv1 chưa cấp phát/ngoài ngữ cảnh (SW 6F00).
 */
public class SlaveApp1 extends Applet {

    public static final String AID_HEX = "1122334455050102";

    public static final byte INS_TINH_DIEM_STATIC = (byte) 0x00;
    public static final byte INS_TINH_DIEM_NON_STATIC_FAIL = (byte) 0x01;

    private SinhVien sv1; // Chưa khởi tạo (null) đúng như ví dụ minh họa lỗi trong mục 5.5

    protected SlaveApp1() {
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new SlaveApp1();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buf = apdu.getBuffer();
        byte ins = buf[ISO7816.OFFSET_INS];
        byte p1 = buf[ISO7816.OFFSET_P1];
        byte p2 = buf[ISO7816.OFFSET_P2];

        AID masterAID = JCSystem.lookupAID(
                MasterApp.SERVER_AID_BYTES, (short) 0, (byte) MasterApp.SERVER_AID_BYTES.length);
        if (masterAID == null) {
            ISOException.throwIt(ISO7816.SW_FILE_NOT_FOUND);
        }

        MasterInterface sio = (MasterInterface) JCSystem.getAppletShareableInterfaceObject(masterAID, (byte) 0x00);
        if (sio == null) {
            ISOException.throwIt(ISO7816.SW_SECURITY_STATUS_NOT_SATISFIED);
        }

        switch (ins) {
            case INS_TINH_DIEM_STATIC: {
                // Theo Kịch bản 2: nếu gửi P1=01, P2=02 (hoặc 00, 00) thì dùng 0x08 và 0x09 như tài liệu
                SinhVien.diemToan = (p1 == 0x01 && p2 == 0x02) || (p1 == 0 && p2 == 0) ? (byte) 0x08 : p1;
                SinhVien.diemVan = (p1 == 0x01 && p2 == 0x02) || (p1 == 0 && p2 == 0) ? (byte) 0x09 : p2;
                SinhVien.diemTB = sio.tinhDiem(SinhVien.diemToan, SinhVien.diemVan);

                buf[0] = SinhVien.diemTB;
                apdu.setOutgoingAndSend((short) 0, (short) 1);
                break;
            }

            case INS_TINH_DIEM_NON_STATIC_FAIL: {
                // Minh họa trường hợp dùng trường non-static trên sv1 (ném ngoại lệ -> 6F 00 No precise diagnosis)
                sv1.diemHoa = (byte) 0x08;
                buf[0] = sv1.diemHoa;
                apdu.setOutgoingAndSend((short) 0, (short) 1);
                break;
            }

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}
