package com.smartcard.dieukien2026.bai4;

import javacard.framework.Shareable;

/**
 * BÀI ĐIỀU KIỆN 2026-2027 - BÀI 4:
 * Giao diện có thể chia sẻ (Shareable) giữa Applet máy chủ và Applet khách.
 */
public interface SalaryShareable extends Shareable {

    /**
     * Xem mức lương của nhân viên dựa vào mã số nhân viên.
     * @param maNV Mã nhân viên (1 byte)
     * @return Mức lương (triệu VNĐ) hoặc -1 (0xFF) nếu không tồn tại.
     */
    byte xemLuong(byte maNV);
}
