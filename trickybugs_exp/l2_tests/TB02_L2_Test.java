import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
    @DisplayName("[Checklist #1] Kiểm tra tìm số nguyên nhỏ nhất thỏa mãn điều kiện N và M với các ràng buộc hợp lệ")
    public void testChecklist1() {
        provideInput("3 3\n1 7\n3 2\n1 7\n");
        Main.main(new String[0]);
        assertEquals("702", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra trường hợp mâu thuẫn điều kiện giữa các chữ số tại cùng một vị trí")
    public void testChecklist2() {
        provideInput("3 2\n2 1\n2 3\n");
        Main.main(new String[0]);
        assertEquals("-1", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra trường hợp chữ số hàng đầu tiên có giá trị 0 khi N > 1")
    public void testChecklist3() {
        provideInput("3 1\n1 0\n");
        Main.main(new String[0]);
        assertEquals("-1", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên tối thiểu cho N")
    public void testChecklist4() {
        provideInput("1 0\n");
        Main.main(new String[0]);
        assertEquals("0", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra giá trị biên tối đa cho N")
    public void testChecklist5() {
        provideInput("3 0\n");
        Main.main(new String[0]);
        assertEquals("100", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra giá trị biên tối thiểu cho M")
    public void testChecklist6() {
        provideInput("2 0\n");
        Main.main(new String[0]);
        assertEquals("10", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra biên tối đa M = 5 với các ràng buộc lặp khớp nhau và chữ số đầu chưa bị ràng buộc")
    public void testChecklist7() {
        provideInput("3 5\n2 4\n3 7\n2 4\n3 7\n2 4\n");
        Main.main(new String[0]);
        assertEquals("147", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra trường hợp N = 1 có ràng buộc chữ số đầu tiên bằng 0 (hợp lệ theo đặc tả)")
    public void testChecklist8() {
        provideInput("1 1\n1 0\n");
        Main.main(new String[0]);
        assertEquals("0", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #9] Kiểm tra N = 1 với ràng buộc chữ số khác 0")
    public void testChecklist9() {
        provideInput("1 1\n1 5\n");
        Main.main(new String[0]);
        assertEquals("5", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #10] Kiểm tra mâu thuẫn ràng buộc tại vị trí 1 khi N = 1")
    public void testChecklist10() {
        provideInput("1 2\n1 0\n1 1\n");
        Main.main(new String[0]);
        assertEquals("-1", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #11] Kiểm tra trường hợp N = 3 chỉ ràng buộc vị trí cuối, chữ số hàng trăm không bị ràng buộc phải tự điền 1")
    public void testChecklist11() {
        provideInput("3 1\n3 5\n");
        Main.main(new String[0]);
        assertEquals("105", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #12] Kiểm tra N = 2 chỉ ràng buộc vị trí 2 bằng 0, chữ số đầu tự điền 1")
    public void testChecklist12() {
        provideInput("2 1\n2 0\n");
        Main.main(new String[0]);
        assertEquals("10", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #13] Kiểm tra chữ số hàng đầu bằng 0 khi N = 2 kết hợp ràng buộc hợp lệ ở vị trí 2")
    public void testChecklist13() {
        provideInput("2 2\n1 0\n2 5\n");
        Main.main(new String[0]);
        assertEquals("-1", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #14] Kiểm tra mâu thuẫn xảy ra ở ràng buộc cuối cùng tại biên tối đa M = 5")
    public void testChecklist14() {
        provideInput("3 5\n1 2\n2 3\n3 4\n1 2\n3 5\n");
        Main.main(new String[0]);
        assertEquals("-1", testOut.toString().trim());
    }
}