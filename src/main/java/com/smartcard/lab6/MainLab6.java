package com.smartcard.lab6;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;
import com.smartcard.lab6.bai1.ShaDigestApplet;
import com.smartcard.lab6.bai2.InitializedShaApplet;
import com.smartcard.lab6.bai3.RsaSignatureApplet;
import com.smartcard.lab6.bai4.AesCipherApplet;
import com.smartcard.lab6.bai5.RandomDataApplet;

import javax.smartcardio.ResponseAPDU;

/**
 * Runner Console kiểm thử trọn bộ BÀI THỰC HÀNH SỐ 6: MẬT MÃ TRONG JAVA CARD
 * Chạy tuần tự cả 5 Applet mẫu (Mục 6.1 -> 6.4).
 */
public class MainLab6 {

    public static void main(String[] args) {
        System.out.println("============================================================================");
        System.out.println("          KIỂM THỬ LAB 6: MẬT MÃ TRONG JAVA CARD (HASH, RSA, AES, RNG)      ");
        System.out.println("============================================================================\n");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, ShaDigestApplet.AID_HEX, ShaDigestApplet.class);
        CardTerminalHelper.installApplet(simulator, InitializedShaApplet.AID_HEX, InitializedShaApplet.class);
        CardTerminalHelper.installApplet(simulator, RsaSignatureApplet.AID_HEX, RsaSignatureApplet.class);
        CardTerminalHelper.installApplet(simulator, AesCipherApplet.AID_HEX, AesCipherApplet.class);
        CardTerminalHelper.installApplet(simulator, RandomDataApplet.AID_HEX, RandomDataApplet.class);

        // 1. Mục 6.1 - Applet1: MessageDigest (SHA-1)
        System.out.println("--- [6.1.1] Applet1: MessageDigest (ALG_SHA) ---");
        CardTerminalHelper.selectApplet(simulator, ShaDigestApplet.AID_HEX);
        ResponseAPDU r1 = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, ShaDigestApplet.INS_HASH, (byte) 0x01, (byte) 0x02);
        printResult("00 00 01 02", r1);

        // 2. Mục 6.1 - Applet2: InitializedMessageDigest (SHA-1)
        System.out.println("\n--- [6.1.2] Applet2: InitializedMessageDigest (ALG_SHA) ---");
        CardTerminalHelper.selectApplet(simulator, InitializedShaApplet.AID_HEX);
        ResponseAPDU r2 = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, InitializedShaApplet.INS_HASH, (byte) 0x01, (byte) 0x02);
        printResult("00 00 01 02", r2);

        // 3. Mục 6.2 - Applet3_RSA: Ký và kiểm tra chữ ký RSA 1024-bit
        System.out.println("\n--- [6.2] Applet3_RSA: Ký số & Xác minh chữ ký RSA-1024 SHA1-PKCS1 ---");
        CardTerminalHelper.selectApplet(simulator, RsaSignatureApplet.AID_HEX);
        ResponseAPDU rSign = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, RsaSignatureApplet.INS_SIGN, (byte) 0x01, (byte) 0x02);
        System.out.println(">> /send 00 00 01 02 (Ký số - trả về " + rSign.getData().length + " byte)");
        System.out.println("<< " + CardTerminalHelper.toHex(rSign.getData()) + " | SW: " + CardTerminalHelper.toHexWord(rSign.getSW()));

        ResponseAPDU rVerify = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, RsaSignatureApplet.INS_VERIFY, (byte) 0x01, (byte) 0x02);
        printResult("00 01 01 02 (Xác minh hợp lệ)", rVerify);

        ResponseAPDU rTamper = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, RsaSignatureApplet.INS_TAMPER_VERIFY, (byte) 0x01, (byte) 0x02);
        printResult("00 02 01 02 (Dữ liệu bị sửa -> false)", rTamper);

        // 4. Mục 6.3 - Applet4_Cipher: Mã hóa & Giải mã AES-128 ECB
        System.out.println("\n--- [6.3] Applet4_Cipher: Mã hóa & Giải mã AES-128 ECB NOPAD ---");
        CardTerminalHelper.selectApplet(simulator, AesCipherApplet.AID_HEX);
        ResponseAPDU rEnc = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, AesCipherApplet.INS_ENCRYPT, (byte) 0x01, (byte) 0x02);
        printResult("00 00 01 02 (Mã hóa)", rEnc);

        ResponseAPDU rDec = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, AesCipherApplet.INS_DECRYPT, (byte) 0x01, (byte) 0x02);
        printResult("00 01 01 02 (Giải mã)", rDec);

        // 5. Mục 6.4 - Applet5_Random: Sinh số ngẫu nhiên
        System.out.println("\n--- [6.4] Applet5_Random: Sinh dữ liệu ngẫu nhiên (10 byte) ---");
        CardTerminalHelper.selectApplet(simulator, RandomDataApplet.AID_HEX);
        ResponseAPDU rRand1 = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, RandomDataApplet.INS_RANDOM, (byte) 0x01, (byte) 0x02);
        printResult("00 00 01 02 (Lần 1)", rRand1);
        ResponseAPDU rRand2 = CardTerminalHelper.sendCommand(simulator, (byte) 0x00, RandomDataApplet.INS_RANDOM, (byte) 0x01, (byte) 0x02);
        printResult("00 00 01 02 (Lần 2)", rRand2);
    }

    private static void printResult(String cmd, ResponseAPDU resp) {
        System.out.println(">> /send " + cmd);
        System.out.println("<< " + CardTerminalHelper.toHex(resp.getData()) + " | SW: " + CardTerminalHelper.toHexWord(resp.getSW()));
    }
}
