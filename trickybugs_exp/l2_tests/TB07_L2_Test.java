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
    private ByteArrayOutputStream outContent;

    @BeforeEach
    public void setUpStreams() {
        outContent = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outContent));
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
    @DisplayName("[Checklist #1] Kiểm tra trường hợp số B khác biệt với A và C")
    public void testChecklist1() {
        provideInput("5 7 5");
        Main.main(new String[]{});
        assertEquals("7", outContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra trường hợp số C khác biệt với A và B")
    public void testChecklist2() {
        provideInput("1 1 7");
        Main.main(new String[]{});
        assertEquals("7", outContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra trường hợp số A khác biệt với B và C sử dụng giá trị biên âm")
    public void testChecklist3() {
        provideInput("-100 100 100");
        Main.main(new String[]{});
        assertEquals("-100", outContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra số khác biệt bằng 0 tại vị trí B")
    public void testChecklist4() {
        provideInput("5 0 5");
        Main.main(new String[]{});
        assertEquals("0", outContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra số khác biệt bằng 0 tại vị trí A với cặp biên âm")
    public void testChecklist5() {
        provideInput("0 -100 -100");
        Main.main(new String[]{});
        assertEquals("0", outContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra cặp số trùng bằng 0, số khác biệt âm tại vị trí C")
    public void testChecklist6() {
        provideInput("0 0 -10");
        Main.main(new String[]{});
        assertEquals("-10", outContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra số khác biệt là giá trị biên dương 100 tại vị trí B")
    public void testChecklist7() {
        provideInput("-100 100 -100");
        Main.main(new String[]{});
        assertEquals("100", outContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra số khác biệt là giá trị biên âm -100 tại vị trí C")
    public void testChecklist8() {
        provideInput("100 100 -100");
        Main.main(new String[]{});
        assertEquals("-100", outContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #9] Kiểm tra cả 3 số đều âm, số khác biệt lớn hơn cặp trùng (vị trí A)")
    public void testChecklist9() {
        provideInput("-5 -50 -50");
        Main.main(new String[]{});
        assertEquals("-5", outContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #10] Kiểm tra cả 3 số đều âm, số khác biệt nhỏ hơn cặp trùng (vị trí C)")
    public void testChecklist10() {
        provideInput("-10 -10 -99");
        Main.main(new String[]{});
        assertEquals("-99", outContent.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #11] Kiểm tra cả 3 số đều dương, số khác biệt nhỏ hơn cặp trùng (vị trí B)")
    public void testChecklist11() {
        provideInput("20 3 20");
        Main.main(new String[]{});
        assertEquals("3", outContent.toString().trim());
    }
}