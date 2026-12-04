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

    private void provideInput(String data) {
        ByteArrayInputStream testIn = new ByteArrayInputStream(data.getBytes());
        System.setIn(testIn);
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra thời điểm đặt món đầu tiên tại time 0")
    public void testChecklist1() throws Exception {
        String input = "10\n10\n10\n10\n10\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("40", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra quy tắc thời gian đặt món là bội số của 10")
    public void testChecklist2() throws Exception {
        String input = "20\n30\n40\n50\n60\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("200", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giới hạn số lượng món được đặt đồng thời")
    public void testChecklist3() throws Exception {
        String input = "1\n1\n1\n1\n1\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("41", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên của A, B, C, D, E tại cận dưới")
    public void testChecklist4() throws Exception {
        String input = "1\n1\n1\n1\n1\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("41", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra giá trị biên của A, B, C, D, E tại cận trên")
    public void testChecklist5() throws Exception {
        String input = "123\n123\n123\n123\n123\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("625", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra tính toán với bộ dữ liệu ví dụ 1")
    public void testChecklist6() throws Exception {
        String input = "29\n20\n7\n35\n120\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("215", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra tính toán với bộ dữ liệu ví dụ 2")
    public void testChecklist7() throws Exception {
        String input = "101\n86\n119\n108\n57\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("481", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra thứ tự sắp xếp linh hoạt các món ăn kết hợp với thời gian phục vụ")
    public void testChecklist8() throws Exception {
        String input = "31\n41\n59\n26\n53\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("200", testOut.toString().trim());
    }
}
