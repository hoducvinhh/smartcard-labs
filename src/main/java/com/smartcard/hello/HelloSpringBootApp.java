package com.smartcard.hello;

import com.licel.jcardsim.smartcardio.CardSimulator;
import com.licel.jcardsim.utils.AIDUtil;
import javacard.framework.AID;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ỨNG DỤNG SPRING BOOT DEMO
 * Chạy trên máy tính (Port 8080) cung cấp REST API cho Web và Mobile gọi vào.
 * 
 * Các endpoint có thể thử nghiệm trên trình duyệt:
 * - http://localhost:8080/hello      : In ra chữ Hello đơn giản từ Spring Boot
 * - http://localhost:8080/card-hello : Spring Boot gửi lệnh APDU đọc chữ Hello từ thẻ Java Card!
 */
@SpringBootApplication
@RestController
public class HelloSpringBootApp {

    private static final String APPLET_AID_HEX = "F000000001";
    private final CardSimulator simulator;

    public HelloSpringBootApp() {
        // Khởi tạo thẻ ảo Java Card ngay trong Spring Boot
        simulator = new CardSimulator();
        AID appletAID = AIDUtil.create(APPLET_AID_HEX);
        simulator.installApplet(appletAID, HelloWorldApplet.class);
        simulator.selectApplet(appletAID);
    }

    /**
     * Endpoint 1: Trả về chữ "Hello" đơn giản
     * Truy cập qua trình duyệt: http://localhost:8080/hello
     */
    @GetMapping("/hello")
    public String sayHello() {
        return "Hello from Spring Boot Server!";
    }

    /**
     * Endpoint 2: Minh chứng thực tế kết nối Spring Boot <-> Java Card qua APDU
     * Khi truy cập: Spring Boot gửi Command APDU 00 01 00 00 xuống thẻ Java Card
     * rồi nhận lại kết quả "Hello World!" trả về dưới dạng JSON cho Web/Mobile!
     * 
     * Truy cập qua trình duyệt: http://localhost:8080/card-hello
     */
    @GetMapping("/card-hello")
    public Map<String, Object> sayCardHello() {
        // Gửi Command APDU: 00 01 00 00
        CommandAPDU command = new CommandAPDU(0x00, 0x01, 0x00, 0x00);
        ResponseAPDU response = simulator.transmitCommand(command);

        String cardMessage = new String(response.getData(), StandardCharsets.US_ASCII);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("source", "Java Card Applet (jCardSim)");
        result.put("appletAID", APPLET_AID_HEX);
        result.put("commandAPDU", "00 01 00 00");
        result.put("statusWord", String.format("%04X", response.getSW()));
        result.put("cardResponseDataHex", toHex(response.getData()));
        result.put("cardMessage", cardMessage);
        return result;
    }

    /**
     * Trang chủ hướng dẫn khi vào http://localhost:8080/
     */
    @GetMapping("/")
    public String home() {
        return "<h3>Spring Boot Java Card Server đang chạy!</h3>"
                + "<ul>"
                + "<li><a href='/hello'>/hello</a> : Endpoint in ra chữ Hello từ Spring Boot</li>"
                + "<li><a href='/card-hello'>/card-hello</a> : Endpoint Spring Boot gửi APDU đọc Hello từ thẻ Java Card</li>"
                + "</ul>";
    }

    private static String toHex(byte[] bytes) {
        if (bytes == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            if (i > 0) sb.append(' ');
            sb.append(String.format("%02X", bytes[i]));
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        SpringApplication.run(HelloSpringBootApp.class, args);
    }
}
