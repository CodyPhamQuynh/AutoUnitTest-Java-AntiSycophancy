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

    private final InputStream standardIn = System.in;
    private final PrintStream standardOut = System.out;
    private ByteArrayOutputStream outputStreamCaptor;

    @BeforeEach
    public void setUp() {
        outputStreamCaptor = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outputStreamCaptor));
    }

    @AfterEach
    public void tearDown() {
        System.setIn(standardIn);
        System.setOut(standardOut);
    }

    private void provideInput(String data) {
        ByteArrayInputStream testIn = new ByteArrayInputStream(data.getBytes());
        System.setIn(testIn);
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra tìm số nguyên nhỏ nhất thỏa mãn các điều kiện ràng buộc với N=3, M=3 và các giá trị khớp nhau")
    public void testChecklist1() {
        String input = "3\n3\n1 7\n3 2\n1 7\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("702", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra trường hợp có mâu thuẫn giữa các điều kiện chữ số tại cùng một vị trí")
    public void testChecklist2() {
        String input = "3\n2\n2 1\n2 3\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("-1", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra trường hợp chữ số hàng đầu tiên bị ràng buộc bằng 0 đối với số có nhiều hơn 1 chữ số")
    public void testChecklist3() {
        String input = "3\n1\n1 0\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("-1", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra biên giới hạn dưới của N và M")
    public void testChecklist4() {
        String input = "1\n0\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("0", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra biên giới hạn trên của N và M")
    public void testChecklist5() {
        String input = "3\n5\n1 2\n2 3\n3 4\n1 2\n2 3\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("234", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra tổ hợp điều kiện s_i và c_i nằm trong các giới hạn giá trị cho phép")
    public void testChecklist6() {
        String input = "3\n2\n1 5\n3 9\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("509", outputStreamCaptor.toString().trim());
    }
}
