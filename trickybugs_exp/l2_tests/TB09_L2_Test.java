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

    private String runMainWithInput(String input) {
        ByteArrayInputStream testIn = new ByteArrayInputStream(input.getBytes());
        System.setIn(testIn);
        Main.main(new String[0]);
        return testOut.toString().trim();
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra luồng chính với chuỗi toàn số 0")
    public void testChecklist1() {
        String output = runMainWithInput("000");
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra luồng chính với chuỗi hỗn hợp 0 và 1 có độ dài lớn")
    public void testChecklist2() {
        String output = runMainWithInput("10010010");
        assertEquals("3", output);
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên với chuỗi có độ dài tối thiểu N = 1")
    public void testChecklist3() {
        String output = runMainWithInput("0");
        assertEquals("0", output);
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên với độ dài chuỗi S đạt giới hạn tối đa 10^5")
    public void testChecklist4() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 100000; i++) {
            sb.append('0');
        }
        String output = runMainWithInput(sb.toString());
        assertEquals("50000", output);
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra trường hợp tối ưu bắt buộc phải tô lại ký tự đầu tiên (bắt đầu bằng 0)")
    public void testChecklist5() {
        String output = runMainWithInput("00101");
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra giá trị biên độ dài tối thiểu N = 1 với ký tự '1'")
    public void testChecklist6() {
        String output = runMainWithInput("1");
        assertEquals("0", output);
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra biên độ dài chẵn nhỏ nhất N = 2 có hai ô cùng màu trắng")
    public void testChecklist7() {
        String output = runMainWithInput("11");
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra chuỗi đã xen kẽ hoàn toàn sẵn bắt đầu bằng '1' (độ dài lẻ)")
    public void testChecklist8() {
        String output = runMainWithInput("1010101");
        assertEquals("0", output);
    }

    @Test
    @DisplayName("[Checklist #9] Kiểm tra chuỗi đồng nhất toàn '1' có độ dài chẵn")
    public void testChecklist9() {
        String output = runMainWithInput("1111");
        assertEquals("2", output);
    }

    @Test
    @DisplayName("[Checklist #10] Kiểm tra trường hợp tối ưu bắt buộc phải tô lại ký tự đầu tiên (bắt đầu bằng '1')")
    public void testChecklist10() {
        String output = runMainWithInput("110101");
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #11] Kiểm tra trường hợp tối ưu bắt buộc phải tô lại ký tự cuối cùng")
    public void testChecklist11() {
        String output = runMainWithInput("01011");
        assertEquals("1", output);
    }
}