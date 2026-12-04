import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MainTest {

    private String runSolver(String input) {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(outContent, true, StandardCharsets.UTF_8));
            Main.main(new String[0]);
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        return outContent.toString(StandardCharsets.UTF_8).trim();
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra tính toán tổng độ ngon và sắp xếp giảm dần cho trường hợp chuẩn")
    public void testChecklist1() {
        String input = "2 2 2 8\n4 6\n1 5\n3 8\n";
        String expected = "19\n17\n15\n14\n13\n12\n10\n8";
        String actual = runSolver(input);
        assertEquals(expected.replaceAll("\\r", ""), actual.replaceAll("\\r", ""));
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra giá trị biên tối thiểu cho X, Y, Z và K")
    public void testChecklist2() {
        String input = "1 1 1 1\n1\n1\n1\n";
        String expected = "3";
        String actual = runSolver(input);
        assertEquals(expected.replaceAll("\\r", ""), actual.replaceAll("\\r", ""));
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên tối đa cho X, Y, Z")
    public void testChecklist3() {
        StringBuilder sb = new StringBuilder();
        sb.append("1000 1000 1000 3000\n");
        sb.append("10000000000");
        for (int i = 1; i < 1000; i++) sb.append(" 1");
        sb.append("\n");
        sb.append("10000000000");
        for (int i = 1; i < 1000; i++) sb.append(" 1");
        sb.append("\n");
        sb.append("10000000000");
        for (int i = 1; i < 1000; i++) sb.append(" 1");
        sb.append("\n");

        String output = runSolver(sb.toString());
        String[] lines = output.split("\\r?\\n");
        assertEquals(3000, lines.length);
        assertEquals("30000000000", lines[0]);
        for (int i = 1; i <= 2997; i++) {
            assertEquals("20000000001", lines[i]);
        }
        assertEquals("10000000002", lines[2998]);
        assertEquals("10000000002", lines[2999]);
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên của độ ngon A_i, B_i, C_i đạt mức tối đa")
    public void testChecklist4() {
        String input = "1 1 1 1\n10000000000\n10000000000\n10000000000\n";
        String expected = "30000000000";
        String actual = runSolver(input);
        assertEquals(expected.replaceAll("\\r", ""), actual.replaceAll("\\r", ""));
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra tổ hợp các giá trị trùng lặp trong danh sách độ ngon")
    public void testChecklist5() {
        String input = "3 3 3 5\n1 10 100\n2 20 200\n1 10 100\n";
        String expected = "400\n310\n310\n301\n301";
        String actual = runSolver(input);
        assertEquals(expected.replaceAll("\\r", ""), actual.replaceAll("\\r", ""));
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra kích thước bất đối xứng, chưa sắp xếp và so sánh số lớn kiểu long")
    public void testChecklist6() {
        String input = "3 2 4 6\n1 10000000000 3000000000\n3000000000 1\n1 10000000000 2 500000000\n";
        String expected = "23000000000\n20000000001\n16000000000\n13500000000\n13000000002\n13000000001";
        String actual = runSolver(input);
        assertEquals(expected.replaceAll("\\r", ""), actual.replaceAll("\\r", ""));
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra tổ hợp lệch sâu theo một mảng (tránh cắt tỉa sai) và đầu vào chưa sắp xếp")
    public void testChecklist7() {
        String input = "5 2 2 6\n996 1000 998 997 999\n1 1000\n1000 10\n";
        String expected = "3000\n2999\n2998\n2997\n2996\n2010";
        String actual = runSolver(input);
        assertEquals(expected.replaceAll("\\r", ""), actual.replaceAll("\\r", ""));
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra biên K=1 với nhiều phần tử, kích thước bất đối xứng chưa sắp xếp")
    public void testChecklist8() {
        String input = "3 1 4 1\n5 20 10\n7\n3 15 8 12\n";
        String expected = "42";
        String actual = runSolver(input);
        assertEquals(expected.replaceAll("\\r", ""), actual.replaceAll("\\r", ""));
    }

    @Test
    @DisplayName("[Checklist #9] Kiểm tra tất cả phần tử bằng nhau và K = X x Y x Z trên mảng bất đối xứng")
    public void testChecklist9() {
        String input = "2 3 2 12\n5 5\n5 5 5\n5 5\n";
        StringBuilder expectedBuilder = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            expectedBuilder.append("15");
            if (i < 11) expectedBuilder.append("\n");
        }
        String actual = runSolver(input);
        assertEquals(expectedBuilder.toString().replaceAll("\\r", ""), actual.replaceAll("\\r", ""));
    }
}