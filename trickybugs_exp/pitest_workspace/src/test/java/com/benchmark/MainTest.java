package com.benchmark;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MainTest {

    private final InputStream originalIn = System.in;
    private final PrintStream originalOut = System.out;
    private ByteArrayOutputStream testOut;

    @BeforeEach
    public void setUpStreams() {
        testOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(testOut));
    }

    @AfterEach
    public void restoreStreams() {
        System.setIn(originalIn);
        System.setOut(originalOut);
    }

    private void provideInput(String data) {
        ByteArrayInputStream testIn = new ByteArrayInputStream(data.getBytes());
        System.setIn(testIn);
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra tìm chi phí nhỏ nhất với luồng chính hợp lệ")
    public void testChecklist1() {
        String input = "3 70\n7 60\n1 80\n4 50\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("4", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra trường hợp không có tuyến đường nào thỏa mãn thời gian T")
    public void testChecklist2() {
        String input = "4 3\n1 1000\n2 4\n3 1000\n4 500\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("TLE", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên dưới của số lượng tuyến đường N")
    public void testChecklist3() {
        String input = "1 10\n5 5\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("5", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên trên của số lượng tuyến đường N")
    public void testChecklist4() {
        StringBuilder input = new StringBuilder("100 1000\n");
        for (int i = 1; i <= 99; i++) {
            input.append((i + 1)).append(" ").append(i).append("\n");
        }
        input.append("1 1000\n");
        provideInput(input.toString());
        Main.main(new String[]{});
        assertEquals("1", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra kết hợp điều kiện thời gian T và chi phí c_i t_i")
    public void testChecklist5() {
        String input = "5 9\n25 8\n5 9\n4 10\n1000 1000\n6 1\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("5", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra tuyến hợp lệ duy nhất có chi phí cực đại c_i = 1000")
    public void testChecklist6() {
        String input = "2 500\n1000 500\n5 501\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("1000", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra đồng thời biên dưới N = 1 và biên trên T = c_i = t_i = 1000")
    public void testChecklist7() {
        String input = "1 1000\n1000 1000\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("1000", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra biên thời gian t_i = T khi chỉ có duy nhất 1 tuyến hợp lệ")
    public void testChecklist8() {
        String input = "2 10\n50 10\n10 11\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("50", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #9] Kiểm tra biên dưới N = 1, T = 1 không có tuyến đường hợp lệ")
    public void testChecklist9() {
        String input = "1 1\n1 2\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("TLE", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #10] Kiểm tra nhiều tuyến trùng chi phí nhỏ nhất c_i hoặc trùng thời gian t_i hợp lệ")
    public void testChecklist10() {
        String input = "3 50\n10 40\n10 50\n20 40\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("10", testOut.toString().trim());
    }
}
