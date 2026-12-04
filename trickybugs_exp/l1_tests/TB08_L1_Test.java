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
    @DisplayName("[Checklist #1] Kiểm tra tổng tiền N được tạo thành bằng cách chỉ mua bánh ngọt (cakes)")
    public void testMainChecklist1() {
        provideInput("8");
        Main.main(new String[]{});
        assertEquals("Yes", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra tổng tiền N được tạo thành bằng cách chỉ mua bánh rán (doughnuts)")
    public void testMainChecklist2() {
        provideInput("14");
        Main.main(new String[]{});
        assertEquals("Yes", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra tổng tiền N được tạo thành bằng sự kết hợp cả cakes và doughnuts")
    public void testMainChecklist3() {
        provideInput("11");
        Main.main(new String[]{});
        assertEquals("Yes", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra trường hợp không thể tạo ra chính xác tổng tiền N")
    public void testMainChecklist4() {
        provideInput("3");
        Main.main(new String[]{});
        assertEquals("No", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra giá trị biên dưới của N")
    public void testMainChecklist5() {
        provideInput("1");
        Main.main(new String[]{});
        assertEquals("No", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra giá trị biên trên của N")
    public void testMainChecklist6() {
        provideInput("100");
        Main.main(new String[]{});
        assertEquals("Yes", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra tổ hợp điều kiện số lượng lớn bánh và doughnuts đạt giới hạn N = 40")
    public void testMainChecklist7() {
        provideInput("40");
        Main.main(new String[]{});
        assertEquals("Yes", outputStreamCaptor.toString().trim());
    }
}
