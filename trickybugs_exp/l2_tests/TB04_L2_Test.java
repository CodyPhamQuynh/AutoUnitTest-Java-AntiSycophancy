import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MainTest {

    private String runMainWithInput(String input) {
        ByteArrayInputStream in = new ByteArrayInputStream(input.getBytes());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        System.setIn(in);
        System.setOut(new PrintStream(out));
        Main.main(new String[]{});
        return out.toString().trim();
    }

    @Test
    @DisplayName("[Checklist #1] Biên tối thiểu D=1, p_1=1, c_1=100 và tổng điểm vừa khít G nhờ điểm thưởng")
    public void testChecklist1() {
        String input = "1 200\n1 100\n";
        String output = runMainWithInput(input);
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #2] Biên tối đa D=10, p_i=100, c_i=10^6, cần giải toàn bộ 1000 bài (bắt lỗi thiếu bitmask toàn 1 hoặc khởi tạo min nhỏ)")
    public void testChecklist2() {
        StringBuilder sb = new StringBuilder();
        sb.append("10 10550000\n");
        for (int i = 0; i < 10; i++) {
            sb.append("100 1000000\n");
        }
        String output = runMainWithInput(sb.toString());
        assertEquals("1000", output);
    }

    @Test
    @DisplayName("[Checklist #3] Biên giải từng phần đúng p_i - 1 bài (sát ngưỡng thưởng) và đạt vừa khít G")
    public void testChecklist3() {
        String input = "2 600\n3 100\n4 100\n";
        String output = runMainWithInput(input);
        assertEquals("3", output);
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra phép chia làm tròn lên (ceiling) khi điểm còn thiếu không chia hết cho 100*i")
    public void testChecklist4() {
        String input = "3 500\n5 100\n5 100\n5 100\n";
        String output = runMainWithInput(input);
        assertEquals("2", output);
    }

    @Test
    @DisplayName("[Checklist #5] Biên c_i = 10^6 ở mức điểm thấp thắng mức điểm cao (chống bẫy tham lam từ cao xuống)")
    public void testChecklist5() {
        String input = "3 1000000\n1 1000000\n10 100\n100 100\n";
        String output = runMainWithInput(input);
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra luồng chính với tập dữ liệu ví dụ 1")
    public void testChecklist6() {
        String input = "2 700\n3 500\n5 800\n";
        String output = runMainWithInput(input);
        assertEquals("3", output);
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra luồng chính với tập dữ liệu ví dụ 2")
    public void testChecklist7() {
        String input = "2 2000\n3 500\n5 800\n";
        String output = runMainWithInput(input);
        assertEquals("7", output);
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra luồng chính với tập dữ liệu ví dụ 3")
    public void testChecklist8() {
        String input = "2 400\n3 500\n5 800\n";
        String output = runMainWithInput(input);
        assertEquals("2", output);
    }

    @Test
    @DisplayName("[Checklist #9] Kiểm tra luồng chính với tập dữ liệu ví dụ 4")
    public void testChecklist9() {
        String input = "5 25000\n20 1000\n40 1000\n50 1000\n30 1000\n1 1000\n";
        String output = runMainWithInput(input);
        assertEquals("66", output);
    }

    @Test
    @DisplayName("[Checklist #10] Bẫy giải từng phần vượt quá p_i (bắt lỗi quên kiểm tra need < p_i)")
    public void testChecklist10() {
        String input = "2 800\n10 100\n2 100\n";
        String output = runMainWithInput(input);
        assertEquals("5", output);
    }

    @Test
    @DisplayName("[Checklist #11] Tổ hợp giải trọn các mức không liên tiếp (bỏ qua mức giữa) đạt vừa khít G")
    public void testChecklist11() {
        String input = "3 1600\n1 600\n10 100\n1 600\n";
        String output = runMainWithInput(input);
        assertEquals("2", output);
    }

    @Test
    @DisplayName("[Checklist #12] Giải trọn mức cao nhất kết hợp giải từng phần ở mức thấp hơn kế tiếp")
    public void testChecklist12() {
        String input = "3 1400\n5 100\n5 100\n2 500\n";
        String output = runMainWithInput(input);
        assertEquals("4", output);
    }
}