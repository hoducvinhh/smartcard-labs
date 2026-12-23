package com.smartcard.lab2.bai2;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.JCSystem;
import javacard.framework.Util;

/**
 * BÀI THỰC HÀNH SỐ 2 - BÀI 2:
 * Applet nhập dữ liệu sinh viên (maSV, hotenSV, ngaysinh, quequan) lưu vào bộ đệm tạm thời.
 * Sau khi người dùng gọi lệnh in ra thì sẽ giải phóng bộ đệm đó đi.
 * 
 * ĐẶC TÍNH BỘ NHỚ:
 * - tempBuffer BẮT BUỘC PHẢI LÀ TRANSIENT OBJECT (RAM):
 *   Khởi tạo bằng JCSystem.makeTransientByteArray(BUFFER_SIZE, JCSystem.CLEAR_ON_DESELECT).
 * 
 * LÝ DO KỸ THUẬT:
 * 1. Dữ liệu chỉ mang tính tạm thời, in ra xong là hủy.
 * 2. Tốc độ đọc ghi RAM cực nhanh, không làm hao mòn tuổi thọ tế bào nhớ EEPROM.
 * 3. Tránh vấn đề Java Card không có bộ gom rác Runtime Garbage Collection.
 * 4. CLEAR_ON_DESELECT giúp tự động xóa sạch dữ liệu nhạy cảm khi rút thẻ / chuyển applet.
 */
public class StudentTempDataApplet extends Applet {

    public static final String AID_HEX = "F000000202";
    public static final byte CLA_DEFAULT = (byte) 0x00;

    // Các lệnh INS
    public static final byte INS_SET_DATA = (byte) 0x10;          // Nhập dữ liệu sinh viên vào bộ đệm tạm
    public static final byte INS_PRINT_AND_CLEAR = (byte) 0x20;   // In dữ liệu ra và giải phóng bộ đệm
    public static final byte INS_CHECK_BUFFER = (byte) 0x30;      // Kiểm tra trạng thái hiện tại của bộ đệm

    public static final short BUFFER_SIZE = 256;

    // BỘ ĐỆM TẠM THỜI VÀ BIẾN ĐỘ DÀI ĐỀU LÀ TRANSIENT (RAM - CLEAR_ON_DESELECT)
    private byte[] tempBuffer;
    private short[] tempLength; // Dùng mảng transient short để tự động reset về 0 khi Deselect/Reset

    protected StudentTempDataApplet() {
        // Khởi tạo mảng tạm trong bộ nhớ RAM
        tempBuffer = JCSystem.makeTransientByteArray(BUFFER_SIZE, JCSystem.CLEAR_ON_DESELECT);
        tempLength = JCSystem.makeTransientShortArray((short) 1, JCSystem.CLEAR_ON_DESELECT);
        register();
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new StudentTempDataApplet();
    }

    @Override
    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }

        byte[] buffer = apdu.getBuffer();
        byte cla = buffer[ISO7816.OFFSET_CLA];
        byte ins = buffer[ISO7816.OFFSET_INS];

        if (cla != CLA_DEFAULT) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }

        switch (ins) {
            case INS_SET_DATA:
                setData(apdu);
                break;

            case INS_PRINT_AND_CLEAR:
                printAndClear(apdu);
                break;

            case INS_CHECK_BUFFER:
                checkBuffer(apdu);
                break;

            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    /**
     * Nhận chuỗi dữ liệu sinh viên từ Host và ghi vào bộ đệm tạm thời trong RAM.
     */
    private void setData(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        short bytesRead = apdu.setIncomingAndReceive();

        if (bytesRead > BUFFER_SIZE) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }

        // Xóa sạch bộ đệm trước khi ghi mới
        Util.arrayFillNonAtomic(tempBuffer, (short) 0, BUFFER_SIZE, (byte) 0x00);

        // Copy dữ liệu từ APDU buffer vào mảng tạm thời RAM
        Util.arrayCopyNonAtomic(buffer, (short) ISO7816.OFFSET_CDATA, tempBuffer, (short) 0, bytesRead);
        tempLength[0] = bytesRead;
    }

    /**
     * Xuất dữ liệu từ bộ đệm tạm gửi về Host, sau đó GIẢI PHÓNG (XÓA SẠCH) bộ đệm ngay lập tức.
     */
    private void printAndClear(APDU apdu) {
        if (tempLength[0] == 0) {
            // Bộ đệm đang trống
            ISOException.throwIt(ISO7816.SW_DATA_INVALID);
        }

        byte[] buffer = apdu.getBuffer();
        short lenToSend = tempLength[0];

        // 1. Copy dữ liệu từ tempBuffer sang APDU buffer để gửi về host
        Util.arrayCopyNonAtomic(tempBuffer, (short) 0, buffer, (short) 0, lenToSend);

        // 2. GIẢI PHÓNG BỘ ĐỆM: Xóa toàn bộ byte về 0x00 và đặt độ dài về 0
        Util.arrayFillNonAtomic(tempBuffer, (short) 0, BUFFER_SIZE, (byte) 0x00);
        tempLength[0] = 0;

        // 3. Đẩy dữ liệu về cho Host
        apdu.setOutgoingAndSend((short) 0, lenToSend);
    }

    /**
     * Kiểm tra trạng thái bộ đệm:
     * Trả về 2 byte: Độ dài hiện tại của dữ liệu trong tempBuffer.
     * Nếu trả về 0 nghĩa là bộ đệm đã được giải phóng hoàn toàn.
     */
    private void checkBuffer(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        Util.setShort(buffer, (short) 0, tempLength[0]);
        apdu.setOutgoingAndSend((short) 0, (short) 2);
    }
}
