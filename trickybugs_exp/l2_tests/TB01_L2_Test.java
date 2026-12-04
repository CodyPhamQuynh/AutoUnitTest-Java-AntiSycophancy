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

    private final InputStream systemIn = System.in;
    private final PrintStream systemOut = System.out;
    private ByteArrayInputStream testIn;
    private ByteArrayOutputStream testOut;

    @BeforeEach
    public void setUpOutput() {
        testOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(testOut));
    }

    @AfterEach
    public void restoreSystemInputOutput() {
        System.setIn(systemIn);
        System.setOut(systemOut);
    }

    private void provideInput(String data) {
        testIn = new ByteArrayInputStream(data.getBytes());
        System.setIn(testIn);
    }

    private String getSystemOutput() {
        return testOut.toString().trim().replace("\r\n", "\n");
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra tính toán khoảng cách Manhattan chính xác giữa học sinh và checkpoint")
    public void testChecklist1() {
        String input = "2 2\n" +
                "2 0\n" +
                "0 0\n" +
                "-1 0\n" +
                "1 0\n";
        provideInput(input);
        Main.main(new String[]{});
        String expected = "2\n1";
        assertEquals(expected, getSystemOutput());
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra quy tắc chọn checkpoint có index nhỏ nhất khi có nhiều checkpoint gần nhất")
    public void testChecklist2() {
        String input = "2 5\n" +
                "0 0\n" +
                "5 5\n" +
                "10 0\n" +
                "0 3\n" +
                "3 0\n" +
                "5 5\n" +
                "5 5\n";
        provideInput(input);
        Main.main(new String[]{});
        String expected = "2\n4";
        assertEquals(expected, getSystemOutput());
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên tối thiểu cho N và M")
    public void testChecklist3() {
        String input = "1 1\n" +
                "-100000000 -100000000\n" +
                "100000000 100000000\n";
        provideInput(input);
        Main.main(new String[]{});
        String expected = "1";
        assertEquals(expected, getSystemOutput());
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên tối đa cho N và M")
    public void testChecklist4() {
        StringBuilder sbInput = new StringBuilder("50 50\n");
        for (int i = 1; i <= 50; i++) {
            sbInput.append(i).append(" 0\n");
        }
        for (int j = 1; j <= 50; j++) {
            sbInput.append(51 - j).append(" 0\n");
        }
        provideInput(sbInput.toString());
        Main.main(new String[]{});

        StringBuilder sbExpected = new StringBuilder();
        for (int i = 50; i >= 1; i--) {
            sbExpected.append(i);
            if (i > 1) {
                sbExpected.append("\n");
            }
        }
        assertEquals(sbExpected.toString(), getSystemOutput());
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra giá trị biên tối thiểu cho tọa độ a_i, b_i, c_j, d_j")
    public void testChecklist5() {
        String input = "1 2\n" +
                "-100000000 -100000000\n" +
                "100000000 100000000\n" +
                "100000000 99999999\n";
        provideInput(input);
        Main.main(new String[]{});
        String expected = "2";
        assertEquals(expected, getSystemOutput());
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra giá trị biên tối đa cho tọa độ a_i, b_i, c_j, d_j")
    public void testChecklist6() {
        String input = "2 2\n" +
                "100000000 100000000\n" +
                "100000000 0\n" +
                "-100000000 -100000000\n" +
                "-100000000 100000000\n";
        provideInput(input);
        Main.main(new String[]{});
        String expected = "2\n1";
        assertEquals(expected, getSystemOutput());
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra định dạng đầu ra đúng N dòng cho N học sinh")
    public void testChecklist7() {
        String input = "3 4\n" +
                "10 10\n" +
                "-10 -10\n" +
                "3 3\n" +
                "1 2\n" +
                "2 3\n" +
                "3 5\n" +
                "3 5\n";
        provideInput(input);
        Main.main(new String[]{});
        String expected = "3\n1\n2";
        assertEquals(expected, getSystemOutput());
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra kết hợp số lượng lớn học sinh và checkpoint với tọa độ cực đại")
    public void testChecklist8() {
        String input = "5 5\n" +
        "-100000000 -100000000\n" +
        "-100000000 100000000\n" +
        "100000000 -100000000\n" +
        "100000000 100000000\n" +
        "0 0\n" +
        "0 0\n" +
        "100000000 100000000\n" +
        "100000000 -100000000\n" +
        "-100000000 100000000\n" +
        "-100000000 -100000000\n";
        provideInput(input);
        Main.main(new String[]{});
        String expected = "5\n4\n3\n2\n1";
        assertEquals(expected, getSystemOutput());
    }

    @Test
    @DisplayName("[Checklist #9] Kiểm tra trường hợp số học sinh nhiều hơn số checkpoint N > M")
    public void testChecklist9() {
        String input = "4 2\n" +
                "-5 -5\n" +
                "0 0\n" +
                "10 10\n" +
                "2 3\n" +
                "-1 -1\n" +
                "4 4\n";
        provideInput(input);
        Main.main(new String[]{});
        String expected = "1\n1\n2\n2";
        assertEquals(expected, getSystemOutput());
    }

    @Test
    @DisplayName("[Checklist #10] Kiểm tra phân biệt khoảng cách Manhattan với Euclid và trị tuyệt đối")
    public void testChecklist10() {
        String input = "2 3\n" +
                "0 0\n" +
                "5 5\n" +
                "4 4\n" +
                "7 0\n" +
                "5 6\n";
        provideInput(input);
        Main.main(new String[]{});
        String expected = "2\n3";
        assertEquals(expected, getSystemOutput());
    }
}