package com.smartcard.hello;

import javacard.framework.APDU;
import javacard.framework.Applet;
import javacard.framework.ISO7816;
import javacard.framework.ISOException;
import javacard.framework.Util;

/**
 * Java Card Applet đầu tiên: trả về chuỗi "Hello World!" khi nhận lệnh APDU.
 */
public class HelloWorldApplet extends Applet {

    // Mã lệnh (INS) để yêu cầu thẻ trả về "Hello World!"
    private static final byte INS_SAY_HELLO = (byte) 0x01;

    // Smart Card không có String/System.out, dữ liệu được lưu dưới dạng mảng byte ASCII
    private static final byte[] HELLO_WORLD = {
        'H', 'e', 'l', 'l', 'o', ' ', 'W', 'o', 'r', 'l', 'd', '!'
    };

    protected HelloWorldApplet() {
        register();
    }

    /**
     * JCRE gọi phương thức install() một lần khi cài đặt Applet lên thẻ.
     */
    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new HelloWorldApplet();
    }

    /**
     * Xử lý các lệnh APDU gửi từ đầu đọc / ứng dụng host tới thẻ.
     */
    @Override
    public void process(APDU apdu) {
        // Bỏ qua xử lý tiếp nếu đây là lệnh SELECT Applet
        if (selectingApplet()) {
            return;
        }

        byte[] buffer = apdu.getBuffer();
        byte cla = buffer[ISO7816.OFFSET_CLA];
        byte ins = buffer[ISO7816.OFFSET_INS];

        // Chỉ chấp nhận CLA chuẩn (0x00) hoặc CLA riêng (0x80)
        if (cla != (byte) 0x00 && cla != (byte) 0x80) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }

        switch (ins) {
            case INS_SAY_HELLO:
                sayHello(apdu);
                break;
            default:
                ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void sayHello(APDU apdu) {
        byte[] buffer = apdu.getBuffer();
        short length = (short) HELLO_WORLD.length;

        // Sao chép mảng byte "Hello World!" vào buffer của APDU và gửi trả về host
        Util.arrayCopyNonAtomic(HELLO_WORLD, (short) 0, buffer, (short) 0, length);
        apdu.setOutgoingAndSend((short) 0, length);
    }
}

