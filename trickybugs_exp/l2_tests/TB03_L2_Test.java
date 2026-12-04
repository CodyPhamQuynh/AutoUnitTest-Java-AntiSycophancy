import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class MainTest {

    private final InputStream originalSystemIn = System.in;
    private final PrintStream originalSystemOut = System.out;
    private ByteArrayOutputStream systemOutContent;

    @BeforeEach
    public void setUpStreams() {
        systemOutContent = new ByteArrayOutputStream();
        System.setOut(new PrintStream(systemOutContent));
    }

    @AfterEach
    public void restoreStreams() {
        System.setIn(originalSystemIn);
        System.setOut(originalSystemOut);
    }

    private void provideInput(String data) {
        ByteArrayInputStream testIn = new ByteArrayInputStream(data.getBytes());
        System.setIn(testIn);
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra thời gian phục vụ món ăn hợp lệ trong khoảng giá trị cho phép")
    public void testChecklist1() throws IOException {
        provideInput("101\n86\n119\n108\n57\n");
        Main.main(new String[0]);
        assertEquals("481", systemOutContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #2] Cả 5 món đều là bội số của 10 (không dư thời gian chờ)")
    public void testChecklist2() throws IOException {
        provideInput("10\n20\n30\n40\n50\n");
        Main.main(new String[0]);
        assertEquals("150", systemOutContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #3] Trộn bội số của 10 với 1 món dư 1 ở vị trí đầu A")
    public void testChecklist3() throws IOException {
        provideInput("11\n10\n20\n30\n40\n");
        Main.main(new String[0]);
        assertEquals("111", systemOutContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #4] Có 2 món cùng chia 10 dư 1 (chỉ được chọn đúng 1 món đặt cuối)")
    public void testChecklist4() throws IOException {
        provideInput("11\n21\n35\n45\n50\n");
        Main.main(new String[0]);
        assertEquals("181", systemOutContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra giá trị biên tối thiểu của thời gian phục vụ món A, B, C, D, E")
    public void testChecklist5() throws IOException {
        provideInput("1\n1\n1\n1\n1\n");
        Main.main(new String[0]);
        assertEquals("41", systemOutContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra giá trị biên tối đa của thời gian phục vụ món A, B, C, D, E")
    public void testChecklist6() throws IOException {
        provideInput("123\n123\n123\n123\n123\n");
        Main.main(new String[0]);
        assertEquals("643", systemOutContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra tổ hợp đặt món với thứ tự tùy ý và thời điểm bắt đầu tại time 0")
    public void testChecklist7() throws IOException {
        provideInput("29\n20\n7\n35\n120\n");
        Main.main(new String[0]);
        assertEquals("215", systemOutContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #8] Món có giá trị lớn nhất lại có số dư khác 0 nhỏ nhất")
    public void testChecklist8() throws IOException {
        provideInput("91\n19\n29\n39\n49\n");
        Main.main(new String[0]);
        assertEquals("231", systemOutContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #9] Món có giá trị nhỏ nhất lại có số dư lớn nhất (9 dư 9, không được chọn đặt cuối)")
    public void testChecklist9() throws IOException {
        provideInput("9\n12\n23\n34\n45\n");
        Main.main(new String[0]);
        assertEquals("142", systemOutContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #10] Tất cả 5 món đều tận cùng bằng 9 (bắt lỗi khởi tạo biên min = 9 với toán tử <)")
    public void testChecklist10() throws IOException {
        provideInput("9\n19\n29\n39\n49\n");
        Main.main(new String[0]);
        assertEquals("149", systemOutContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #11] Trộn bội số của 10 với duy nhất 1 món tận cùng bằng 9 ở vị trí cuối E")
    public void testChecklist11() throws IOException {
        provideInput("10\n20\n30\n40\n19\n");
        Main.main(new String[0]);
        assertEquals("119", systemOutContent.toString().trim());
    }
}