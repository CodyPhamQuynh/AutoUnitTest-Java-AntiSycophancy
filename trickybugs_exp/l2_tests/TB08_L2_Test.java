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
    @DisplayName("[Checklist #1] Kiểm tra luồng chính với tổng tiền N có thể chia hết hoặc tạo thành từ tổ hợp giá bánh kem và bánh rán")
    public void testMainChecklist1() {
        provideInput("11");
        Main.main(new String[]{});
        assertEquals("Yes", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra giá trị biên dưới của N")
    public void testMainChecklist2() {
        provideInput("1");
        Main.main(new String[]{});
        assertEquals("No", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên trên của N")
    public void testMainChecklist3() {
        provideInput("100");
        Main.main(new String[]{});
        assertEquals("Yes", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra luồng ngoại lệ khi tổng tiền N không thể tạo thành từ bất kỳ tổ hợp số lượng bánh nào")
    public void testMainChecklist4() {
        provideInput("3");
        Main.main(new String[]{});
        assertEquals("No", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra trường hợp chỉ mua 1 bánh kem, 0 bánh rán (giá trị nhỏ nhất có thể mua)")
    public void testMainChecklist5() {
        provideInput("4");
        Main.main(new String[]{});
        assertEquals("Yes", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra trường hợp chỉ mua 1 bánh rán, 0 bánh kem")
    public void testMainChecklist6() {
        provideInput("7");
        Main.main(new String[]{});
        assertEquals("Yes", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra trường hợp chỉ mua nhiều bánh rán, 0 bánh kem (cách biểu diễn duy nhất là 2 bánh rán)")
    public void testMainChecklist7() {
        provideInput("14");
        Main.main(new String[]{});
        assertEquals("Yes", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra giá trị không ghép được nằm giữa giá 1 bánh kem và 1 bánh rán")
    public void testMainChecklist8() {
        provideInput("6");
        Main.main(new String[]{});
        assertEquals("No", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #9] Kiểm tra giá trị không ghép được lớn hơn 7 nhưng không chia hết theo tổ hợp")
    public void testMainChecklist9() {
        provideInput("13");
        Main.main(new String[]{});
        assertEquals("No", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #10] Kiểm tra giá trị lớn nhất không thể biểu diễn từ tổ hợp 4 và 7 (biên Frobenius)")
    public void testMainChecklist10() {
        provideInput("17");
        Main.main(new String[]{});
        assertEquals("No", testOut.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #11] Kiểm tra mốc chuyển tiếp ngay sau biên không biểu diễn được và cận trên phối hợp 2 loại bánh")
    public void testMainChecklist11() {
        provideInput("18");
        Main.main(new String[]{});
        assertEquals("Yes", testOut.toString().trim());

        testOut.reset();
        provideInput("99");
        Main.main(new String[]{});
        assertEquals("Yes", testOut.toString().trim());
    }
}