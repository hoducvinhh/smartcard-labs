package com.smartcard.lab3.bai2;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.smartcard.common.CardTerminalHelper;

import javax.smartcardio.ResponseAPDU;
import java.util.Arrays;

/**
 * Runner Console kiểm thử Bài thực hành 3 - Bài 2 (Mục 3.3):
 * Chứng minh chỉ có đối tượng liên tục (Persistent) mới tham gia giao dịch;
 * đối tượng tạm thời (Transient) và biến cục bộ (Local variable) không bị hoàn tác khi abort.
 */
public class MainLab3Bai2 {

    public static void main(String[] args) {
        System.out.println("=========================================================================");
        System.out.println(" KIỂM THỬ LAB 3 - BÀI 2: PERSISTENT VS TRANSIENT & LOCAL TRONG GIAO DỊCH ");
        System.out.println("=========================================================================\n");

        CardSimulator simulator = new CardSimulator();
        CardTerminalHelper.installApplet(simulator, TransactionScopeApplet.AID_HEX, TransactionScopeApplet.class);
        CardTerminalHelper.selectApplet(simulator, TransactionScopeApplet.AID_HEX);
        System.out.println("Đã SELECT TransactionScopeApplet (AID: " + TransactionScopeApplet.AID_HEX + ")\n");

        // Ca 1: Đúng theo tài liệu (INS = 0x00 -> abortTransaction)
        System.out.println("--- CA 1: Gửi lệnh 00 00 01 02 (Thực hiện cập nhật rồi gọi abortTransaction) ---");
        ResponseAPDU abortResp = CardTerminalHelper.sendCommand(
                simulator, TransactionScopeApplet.CLA_DEFAULT, TransactionScopeApplet.INS_TEST_ABORT, (byte) 0x01, (byte) 0x02);
        printBreakdown(abortResp);

        // Ca 2: Đối chiếu với commitTransaction (INS = 0x01)
        System.out.println("\n--- CA 2 (Đối chiếu): Gửi lệnh 00 01 01 02 (Gọi commitTransaction) ---");
        ResponseAPDU commitResp = CardTerminalHelper.sendCommand(
                simulator, TransactionScopeApplet.CLA_DEFAULT, TransactionScopeApplet.INS_TEST_COMMIT, (byte) 0x01, (byte) 0x02);
        printBreakdown(commitResp);
    }

    private static void printBreakdown(ResponseAPDU response) {
        byte[] data = response.getData();
        System.out.println("<< Response Full: " + CardTerminalHelper.toHex(data)
                + " | SW: " + CardTerminalHelper.toHexWord(response.getSW()));
        if (data.length == 7) {
            String b1 = CardTerminalHelper.toHex(Arrays.copyOfRange(data, 0, 3));
            String b2 = CardTerminalHelper.toHex(Arrays.copyOfRange(data, 3, 6));
            String local = CardTerminalHelper.toHex(Arrays.copyOfRange(data, 6, 7));
            System.out.println("   + buffer1 (Persistent EEPROM) : " + b1);
            System.out.println("   + buffer2 (Transient RAM)     : " + b2);
            System.out.println("   + a_local (Biến cục bộ Stack) : " + local);
        }
    }
}
