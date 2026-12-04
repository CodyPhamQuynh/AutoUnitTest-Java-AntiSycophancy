import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

public class MainTest {

    private int runMainWithInput(String input) {
        ByteArrayInputStream in = new ByteArrayInputStream(input.getBytes());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        System.setIn(in);
        System.setOut(new PrintStream(out));

        Main.main(new String[]{});

        String output = out.toString().trim();
        return Integer.parseInt(output);
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra luồng chính với chuỗi toàn số 0")
    public void testChecklist1() {
        int result = runMainWithInput("000");
        assertEquals(1, result);
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra luồng chính với chuỗi xen kẽ phức tạp")
    public void testChecklist2() {
        int result = runMainWithInput("10010010");
        assertEquals(3, result);
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên với chiều dài chuỗi S tối thiểu")
    public void testChecklist3() {
        int result = runMainWithInput("0");
        assertEquals(0, result);
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra ràng buộc kích thước tối đa của chuỗi S")
    public void testChecklist4() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 100000; i++) {
            sb.append(i % 2);
        }
        int result = runMainWithInput(sb.toString());
        assertEquals(0, result);
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra tính hợp lệ của ký tự trong chuỗi S")
    public void testChecklist5() {
        int result = runMainWithInput("1");
        assertEquals(0, result);
    }
}
