package com.smartcard.lab1;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.bai3.CalculatorApplet;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.lab1.bai1.KmaHelloApplet;
import com.smartcard.lab1.bai2.FixedInfoApplet;
import com.smartcard.lab1.bai3.AreaApplet;
import com.smartcard.lab1.bai4.StudentStringLab1Applet;

import javax.smartcardio.ResponseAPDU;

/**
 * Runner Console kiểm thử trọn bộ BÀI TẬP BÀI THỰC HÀNH SỐ 1 trong gói lab1:
 * - Luyện tập: Máy tính bỏ túi (CalculatorApplet)
 * - Bài 1: In ra chữ "Xin chao, KMA"
 * - Bài 2: 3 chức năng fix sẵn (Họ tên, Ngày sinh, Cả hai)
 * - Bài 3: Tính diện tích Hình vuông và Hình chữ nhật
 * - Bài 4: Nhập chuỗi MSV#HoTen#NgaySinh#QueQuan và in riêng lẻ + cả chuỗi
 */
public class MainLab1 {

    public static void main(String[] args) {
        System.out.println("==========================================================================");
        System.out.println("          KIỂM THỬ TRỌN BỘ BÀI TẬP BÀI THỰC HÀNH SỐ 1 (LAB 1)            ");
        System.out.println("==========================================================================\n");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, CalculatorApplet.AID_HEX, CalculatorApplet.class);
        CardTerminalHelper.installApplet(simulator, KmaHelloApplet.AID_HEX, KmaHelloApplet.class);
        CardTerminalHelper.installApplet(simulator, FixedInfoApplet.AID_HEX, FixedInfoApplet.class);
        CardTerminalHelper.installApplet(simulator, AreaApplet.AID_HEX, AreaApplet.class);
        CardTerminalHelper.installApplet(simulator, StudentStringLab1Applet.AID_HEX, StudentStringLab1Applet.class);

        // 0. Luyện tập Máy tính bỏ túi
        System.out.println("--- [LUYỆN TẬP] Máy tính bỏ túi (AID: " + CalculatorApplet.AID_HEX + ") ---");
        CardTerminalHelper.selectApplet(simulator, CalculatorApplet.AID_HEX);
        ResponseAPDU rCalc1 = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, CalculatorApplet.INS_ADD, (byte) 12, (byte) 8);
        ResponseAPDU rCalc2 = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, CalculatorApplet.INS_DIV, (byte) 10, (byte) 0);
        System.out.println("12 + 8 => " + CardTerminalHelper.getResponseString(rCalc1) + " (SW: " + CardTerminalHelper.toHexWord(rCalc1.getSW()) + ")");
        System.out.println("10 / 0 => SW: " + CardTerminalHelper.toHexWord(rCalc2.getSW()) + " (Lỗi chia cho 0)");

        // 1. Bài 1: In ra chữ "Xin chao, KMA"
        System.out.println("\n--- [BÀI 1] In ra 'Xin chao, KMA' (AID: " + KmaHelloApplet.AID_HEX + ") ---");
        CardTerminalHelper.selectApplet(simulator, KmaHelloApplet.AID_HEX);
        ResponseAPDU rBai1 = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, KmaHelloApplet.INS_XIN_CHAO, (byte) 0x00, (byte) 0x00);
        System.out.println("00 01 00 00 => \"" + CardTerminalHelper.getResponseString(rBai1) + "\" (SW: " + CardTerminalHelper.toHexWord(rBai1.getSW()) + ")");

        // 2. Bài 2: 3 chức năng fix sẵn
        System.out.println("\n--- [BÀI 2] 3 chức năng fix sẵn (AID: " + FixedInfoApplet.AID_HEX + ") ---");
        CardTerminalHelper.selectApplet(simulator, FixedInfoApplet.AID_HEX);
        ResponseAPDU rB2_1 = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, FixedInfoApplet.INS_GET_NAME, (byte) 0x00, (byte) 0x00);
        ResponseAPDU rB2_2 = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, FixedInfoApplet.INS_GET_DOB, (byte) 0x00, (byte) 0x00);
        ResponseAPDU rB2_3 = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, FixedInfoApplet.INS_GET_BOTH, (byte) 0x00, (byte) 0x00);
        System.out.println("CN 1 (Họ tên)        => " + CardTerminalHelper.getResponseString(rB2_1) + " (SW: " + CardTerminalHelper.toHexWord(rB2_1.getSW()) + ")");
        System.out.println("CN 2 (Ngày sinh)     => " + CardTerminalHelper.getResponseString(rB2_2) + " (SW: " + CardTerminalHelper.toHexWord(rB2_2.getSW()) + ")");
        System.out.println("CN 3 (Tên & Ng.sinh) => " + CardTerminalHelper.getResponseString(rB2_3) + " (SW: " + CardTerminalHelper.toHexWord(rB2_3.getSW()) + ")");

        // 3. Bài 3: Diện tích Hình vuông & Hình chữ nhật
        System.out.println("\n--- [BÀI 3] Diện tích Hình vuông & Hình chữ nhật (AID: " + AreaApplet.AID_HEX + ") ---");
        CardTerminalHelper.selectApplet(simulator, AreaApplet.AID_HEX);
        ResponseAPDU rSq = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, AreaApplet.INS_SQUARE, (byte) 6, (byte) 0);
        ResponseAPDU rRect = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, AreaApplet.INS_RECTANGLE, (byte) 8, (byte) 5);
        ResponseAPDU rErr = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, AreaApplet.INS_RECTANGLE, (byte) 8, (byte) 0);
        System.out.println("Diện tích Hình vuông (cạnh = 6)        => S = " + CardTerminalHelper.getResponseString(rSq) + " (SW: " + CardTerminalHelper.toHexWord(rSq.getSW()) + ")");
        System.out.println("Diện tích Hình chữ nhật (dài=8, rộng=5) => S = " + CardTerminalHelper.getResponseString(rRect) + " (SW: " + CardTerminalHelper.toHexWord(rRect.getSW()) + ")");
        System.out.println("Diện tích Hình chữ nhật (rộng=0 - lỗi)  => SW: " + CardTerminalHelper.toHexWord(rErr.getSW()));

        // 4. Bài 4: Nhập chuỗi thông tin sinh viên và in tách / in cả chuỗi
        System.out.println("\n--- [BÀI 4] Nhập chuỗi thông tin sinh viên (AID: " + StudentStringLab1Applet.AID_HEX + ") ---");
        CardTerminalHelper.selectApplet(simulator, StudentStringLab1Applet.AID_HEX);
        String studentStr = "CT070263#HO DUC VINH#07/01/2004#QUYNH ANH, NGHE AN";
        ResponseAPDU rSet = CardTerminalHelper.sendStringCommand(
                simulator, (byte) 0x00, StudentStringLab1Applet.INS_SET_DATA, (byte) 0x00, (byte) 0x00, studentStr);
        System.out.println("Gửi chuỗi: \"" + studentStr + "\" => SW: " + CardTerminalHelper.toHexWord(rSet.getSW()));

        printStudentField(simulator, "In cả chuỗi ", StudentStringLab1Applet.OPT_ALL);
        printStudentField(simulator, "In Mã SV    ", StudentStringLab1Applet.OPT_MSV);
        printStudentField(simulator, "In Họ tên   ", StudentStringLab1Applet.OPT_NAME);
        printStudentField(simulator, "In Ngày sinh", StudentStringLab1Applet.OPT_DOB);
        printStudentField(simulator, "In Quê quán ", StudentStringLab1Applet.OPT_HOMETOWN);
    }

    private static void printStudentField(CardSimulator sim, String label, byte option) {
        ResponseAPDU resp = CardTerminalHelper.sendCommand(
                sim, (byte) 0x00, StudentStringLab1Applet.INS_GET_DATA, option, (byte) 0x00);
        System.out.println("  + " + label + ": " + CardTerminalHelper.getResponseString(resp)
                + " (SW: " + CardTerminalHelper.toHexWord(resp.getSW()) + ")");
    }
}
