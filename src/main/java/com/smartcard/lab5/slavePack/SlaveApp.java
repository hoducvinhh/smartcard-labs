package com.smartcard.lab5.slavePack;

import com.smartcard.lab5.masterPack.MasterApp;
import com.smartcard.lab5.masterPack.MasterInterface;
import javacard.framework.AID;
import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.JCSystem;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 5 - APPLET KHÁCH (SLAVE / CLIENT APPLET - MỤC 5.4 & 5.5 KỊCH BẢN 1)
 *
 * AID mặc định theo tài liệu: 11 22 33 44 55 05 01 01 ("1122334455050101")
 *
 * Các lệnh INS hỗ trợ:
 * - INS 0x00 (Mục 5.4): Lấy mảng từ MasterApp thông qua Global APDU buffer `buf` -> 01 02 03 04 05 (SW 9000)
 * - INS 0x01 (Mục 5.5): Thử truyền mảng cục bộ `new byte[5]` của Slave -> Bị Firewall chặn (SW 6F00)
 * - INS 0x02 (Mục 5.5 - Kịch bản 1): Gọi sio.tinhDiem(diemToan, diemVan) với kiểu cơ bản byte.
 *   (Mặc định 8 và 9 nếu P1=0, P2=0 -> kết quả 0x08; hoặc truyền P1=Toán, P2=Văn).
 * - INS 0x03: Thử gọi getAppletShareableInterfaceObject với parameter = 0x01 -> bị Master từ chối (SW 6982).
 */
public class SlaveApp extends Applet {

    public static final String AID_HEX = "1122334455050101";

    public static final byte INS_GET_ARRAY_GLOBAL = (byte) 0x00;
    public static final byte INS_GET_ARRAY_LOCAL_FAIL = (byte) 0x01;
    public static final byte INS_TINH_DIEM_PRIMITIVE = (byte) 0x02;
    public static final byte INS_TEST_BAD_PARAM = (byte) 0x03;

    protected SlaveApp() {
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new SlaveApp();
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

        switch (ins) {
            case INS_GET_ARRAY_GLOBAL: {
                MasterInterface sio = requestSio((byte) 0x00);
                // Truyền bộ đệm APDU toàn cục (Global Array) -> Hợp lệ qua Firewall
                short len = sio.getArray(buf);
                apdu.setOutgoingAndSend((short) 0, len);
                break;
            }

            case INS_GET_ARRAY_LOCAL_FAIL: {
                MasterInterface sio = requestSio((byte) 0x00);
                // Mục 5.5: Sử dụng mảng riêng của Slave làm đối số -> Firewall ném SecurityException (SW 6F00)
                byte[] array = new byte[5];
                short len = sio.getArray(array);
                Util.arrayCopyNonAtomic(array, (short) 0, buf, (short) 0, len);
                apdu.setOutgoingAndSend((short) 0, len);
                break;
            }

            case INS_TINH_DIEM_PRIMITIVE: {
                MasterInterface sio = requestSio((byte) 0x00);
                // Theo Kịch bản 1: nếu gửi 00 02 00 00 dùng mặc định Toán=8, Văn=9; hoặc lấy P1, P2
                byte diemToan = (p1 == 0 && p2 == 0) ? (byte) 0x08 : p1;
                byte diemVan = (p1 == 0 && p2 == 0) ? (byte) 0x09 : p2;

                byte diemTB = sio.tinhDiem(diemToan, diemVan);
                buf[0] = diemTB;
                apdu.setOutgoingAndSend((short) 0, (short) 1);
                break;
            }

            case INS_TEST_BAD_PARAM: {
                byte param = (p1 == 0) ? (byte) 0x01 : p1;
                requestSio(param);
                break;
            }

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private MasterInterface requestSio(byte parameter) {
        AID masterAID = JCSystem.lookupAID(
                MasterApp.SERVER_AID_BYTES, (short) 0, (byte) MasterApp.SERVER_AID_BYTES.length);
        if (masterAID == null) {
            ISOException.throwIt(ISO7816.SW_FILE_NOT_FOUND);
        }

        MasterInterface sio = (MasterInterface) JCSystem.getAppletShareableInterfaceObject(masterAID, parameter);
        if (sio == null) {
            // Master từ chối cấp SIO (do parameter != 0x00)
            ISOException.throwIt(ISO7816.SW_SECURITY_STATUS_NOT_SATISFIED);
        }
        return sio;
    }
}
