package com.smartcard.lab5.masterPack;

import javacard.framework.Shareable;

/**
 * BÀI THỰC HÀNH SỐ 5 - GIAO DIỆN CÓ THỂ CHIA SẺ (Shareable Interface)
 * Mở rộng javacard.framework.Shareable để định nghĩa các dịch vụ mà MasterApp
 * cho phép các Applet khách (SlaveApp) truy cập vượt qua Applet Firewall.
 */
public interface MasterInterface extends Shareable {

    /**
     * Mục 5.4: Chia sẻ mảng byte testArray từ MasterApp sang Applet khách.
     * Lưu ý Firewall: Tham số array phải là mảng toàn cục (APDU buffer),
     * nếu truyền mảng heap của riêng Applet khách sẽ bị Firewall chặn (6F00).
     */
    short getArray(byte[] array);

    /**
     * Mục 5.5: Tính điểm trung bình theo hệ số 6*Toán + 4*Văn / 10
     * bằng kiểu dữ liệu cơ bản (byte).
     */
    byte tinhDiem(byte diemToan, byte diemVan);
}
