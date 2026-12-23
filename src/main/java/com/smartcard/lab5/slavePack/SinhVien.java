package com.smartcard.lab5.slavePack;

/**
 * BÀI THỰC HÀNH SỐ 5 - MỤC 5.5 (KỊCH BẢN 2):
 * Lớp SinhVien có các trường tĩnh công khai (public static)
 * để Applet khách sử dụng trong bối cảnh tương tác với SIO.
 */
public class SinhVien {
    public static byte diemToan;
    public static byte diemVan;
    public static byte diemTB;

    // Trường non-static dùng để minh họa trường hợp không hợp lệ khi không khởi tạo / truyền đối tượng
    public byte diemHoa;
}
