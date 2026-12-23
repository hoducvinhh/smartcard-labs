package com.smartcard.lab3.bai1;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;

import javax.smartcardio.ResponseAPDU;

/**
 * Runner Console kiểm thử Bài thực hành 3 - Bài 1 (Mục 3.2 - Applet1):
 * Kiểm chứng cơ chế beginTransaction / abortTransaction / commitTransaction
 * trên mảng dữ liệu liên tục (Persistent EEPROM).
 */
public class MainLab3Bai1 {

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("   KIỂM THỬ LAB 3 - BÀI 1: GIAO DỊCH TRÊN MẢNG PERSISTENT (EEPROM)   ");
        System.out.println("====================================================================\n");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, TransactionArrayApplet.AID_HEX, TransactionArrayApplet.class);
        CardTerminalHelper.selectApplet(simulator, TransactionArrayApplet.AID_HEX);
        System.out.println("Đã SELECT TransactionArrayApplet (AID: " + TransactionArrayApplet.AID_HEX + ")\n");

        // 1. Đọc buffer2 trước khi chạy giao dịch: 00 01 01 02
        System.out.println("--- BƯỚC 1: Đọc buffer2 ban đầu (APDU: 00 01 01 02) ---");
        ResponseAPDU r1 = CardTerminalHelper.sendCommand(
                simulator, TransactionArrayApplet.CLA_DEFAULT, TransactionArrayApplet.INS_SEND, (byte) 0x01, (byte) 0x02);
        printResponse(r1);

        // 2. Thực hiện giao dịch hủy tại i == 5, commit i > 5: 00 00 01 02
        System.out.println("\n--- BƯỚC 2: Chạy giao dịch (hủy khi i=5, commit khi i>5) (APDU: 00 00 01 02) ---");
        ResponseAPDU r2 = CardTerminalHelper.sendCommand(
                simulator, TransactionArrayApplet.CLA_DEFAULT, TransactionArrayApplet.INS_TRANSACTION, (byte) 0x01, (byte) 0x02);
        printResponse(r2);

        // 3. Đọc lại buffer2 sau giao dịch: 00 01 01 02
        System.out.println("\n--- BƯỚC 3: Đọc buffer2 sau giao dịch (APDU: 00 01 01 02) ---");
        ResponseAPDU r3 = CardTerminalHelper.sendCommand(
                simulator, TransactionArrayApplet.CLA_DEFAULT, TransactionArrayApplet.INS_SEND, (byte) 0x01, (byte) 0x02);
        printResponse(r3);
        System.out.println("-> Giải thích: Phần tử i=0..5 bị abortTransaction() hoàn tác về 00; i=6..9 được commit!");

        // 4. Reset và chạy Ví dụ 1 (Commit toàn phần 10 byte)
        System.out.println("\n--- BƯỚC 4 (Ví dụ 1): Reset buffer2 và commit toàn bộ 10 phần tử ---");
        CardTerminalHelper.sendCommand(
                simulator, TransactionArrayApplet.CLA_DEFAULT, TransactionArrayApplet.INS_RESET_DATA, (byte) 0x00, (byte) 0x00);
        CardTerminalHelper.sendCommand(
                simulator, TransactionArrayApplet.CLA_DEFAULT, TransactionArrayApplet.INS_COMMIT_ALL, (byte) 0x00, (byte) 0x00);
        ResponseAPDU r4 = CardTerminalHelper.sendCommand(
                simulator, TransactionArrayApplet.CLA_DEFAULT, TransactionArrayApplet.INS_SEND, (byte) 0x01, (byte) 0x02);
        printResponse(r4);
    }

    private static void printResponse(ResponseAPDU response) {
        String dataHex = CardTerminalHelper.toHex(response.getData());
        String swHex = CardTerminalHelper.toHexWord(response.getSW());
        if (dataHex.isEmpty()) {
            System.out.println("<< Response: " + swHex);
        } else {
            System.out.println("<< Response: " + dataHex + " | SW: " + swHex);
        }
    }
}
