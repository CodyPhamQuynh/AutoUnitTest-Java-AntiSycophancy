import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MainTest {

    private String runSolverWithInput(String input) {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayInputStream inContent = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();

        try {
            System.setIn(inContent);
            System.setOut(new PrintStream(outContent));

            Main.main(new String[0]);

            // Trả về kết quả sau khi loại bỏ ký tự xuống dòng ở cuối nếu có để so sánh chính xác
            return outContent.toString(StandardCharsets.UTF_8).trim();
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra luồng chính với tập hợp chuỗi S_i hợp lệ")
    public void testChecklist1() {
        String input = "3\ncbaa\ndaacc\nacacac\n";
        String output = runSolverWithInput(input);
        assertEquals("aac", output);
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra trường hợp kết quả trả về chuỗi rỗng")
    public void testChecklist2() {
        String input = "3\na\naa\nb\n";
        String output = runSolverWithInput(input);
        assertEquals("", output);
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên n = 1 với chuỗi chưa sắp xếp thứ tự từ điển")
    public void testChecklist3() {
        String input = "1\ndcba\n";
        String output = runSolverWithInput(input);
        assertEquals("abcd", output);
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên độ dài chuỗi `S_i` = 1` có ký tự chung")
    public void testChecklist4() {
        String input = "3\na\na\na\n";
        String output = runSolverWithInput(input);
        assertEquals("a", output);
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra tổ hợp nhiều ký tự chung lặp lại và sắp xếp từ điển")
    public void testChecklist5() {
        String input = "3\nzzbbaa\nabzzba\nbzaa\n";
        String output = runSolverWithInput(input);
        assertEquals("aabz", output);
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra ký tự biên của bảng chữ cái thường ('a' và 'z')")
    public void testChecklist6() {
        String input = "3\nzzza\nazzz\nzza\n";
        String output = runSolverWithInput(input);
        assertEquals("azz", output);
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra cập nhật tần suất nhỏ nhất khi ký tự giảm ở chuỗi giữa hoặc mất ở chuỗi cuối")
    public void testChecklist7() {
        String input = "3\naaabbbccd\nabbbccd\naaabcc\n";
        String output = runSolverWithInput(input);
        assertEquals("abcc", output);
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra giá trị biên cận trên độ dài `S_i` = 50toàn ký tự giống nhau'z'`")
    public void testChecklist8() {
        StringBuilder sb1 = new StringBuilder();
        StringBuilder sb2 = new StringBuilder();
        for (int i = 0; i < 50; i++) {
            sb1.append('z');
            sb2.append('z');
        }
        String input = "2\n" + sb1.toString() + "\n" + sb2.toString() + "\n";
        String expected = sb1.toString();
        String output = runSolverWithInput(input);
        assertEquals(expected, output);
    }

    @Test
    @DisplayName("[Checklist #9] Kiểm tra giá trị biên cận trên số lượng chuỗi n = 50 với ký tự chỉ mất ở chuỗi thứ 50")
    public void testChecklist9() {
        StringBuilder inputBuilder = new StringBuilder("50\n");
        for (int i = 0; i < 49; i++) {
            inputBuilder.append("zba\n");
        }
        inputBuilder.append("ab\n");
        String output = runSolverWithInput(inputBuilder.toString());
        assertEquals("ab", output);
    }

    @Test
    @DisplayName("[Checklist #10] Kiểm tra nhiều chuỗi độ dài lớn hoàn toàn rời nhau không có ký tự chung")
    public void testChecklist10() {
        String input = "3\nabcdef\nghijkl\nmnopqr\n";
        String output = runSolverWithInput(input);
        assertEquals("", output);
    }
}