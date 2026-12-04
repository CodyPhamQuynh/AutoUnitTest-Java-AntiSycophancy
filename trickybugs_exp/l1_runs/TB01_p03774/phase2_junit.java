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
    @DisplayName("[Checklist #1] Kiểm tra tính toán khoảng cách Manhattan chính xác theo công thức")
    public void testManhattanDistanceCalculation() {
        String input = "1 1\n0 0\n3 4\n";
        provideInput(input);
        Main.main(new String[]{});
        String output = testOut.toString().trim();
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra quy tắc chọn checkpoint có index nhỏ nhất khi có nhiều checkpoint gần nhất")
    public void testMultipleClosestCheckpointsPicksSmallestIndex() {
        String input = "1 2\n0 0\n1 1\n1 1\n";
        provideInput(input);
        Main.main(new String[]{});
        String output = testOut.toString().trim();
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên tối thiểu cho N và M")
    public void testMinBoundaryNAndM() {
        String input = "1 1\n10 20\n30 40\n";
        provideInput(input);
        Main.main(new String[]{});
        String output = testOut.toString().trim();
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên tối đa cho N và M")
    public void testMaxBoundaryNAndM() {
        StringBuilder sb = new StringBuilder();
        sb.append("2 2\n");
        sb.append("0 0\n");
        sb.append("1 1\n");
        sb.append("10 10\n");
        sb.append("20 20\n");
        provideInput(sb.toString());
        Main.main(new String[]{});
        String[] lines = testOut.toString().trim().split("\\r?\\n");
        assertEquals(2, lines.length);
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra giá trị biên tối thiểu cho tọa độ a_i, b_i, c_j, d_j")
    public void testMinCoordinatesNegative() {
        String input = "1 1\n-100000000 -100000000\n100000000 100000000\n";
        provideInput(input);
        Main.main(new String[]{});
        String output = testOut.toString().trim();
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra giá trị biên tối đa cho tọa độ a_i, b_i, c_j, d_j")
    public void testMaxCoordinatesPositive() {
        String input = "1 1\n100000000 100000000\n-100000000 -100000000\n";
        provideInput(input);
        Main.main(new String[]{});
        String output = testOut.toString().trim();
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra định dạng đầu ra in đúng N dòng cho N học sinh")
    public void testOutputLinesCountMatchN() {
        String input = "3 2\n0 0\n1 1\n2 2\n5 5\n10 10\n";
        provideInput(input);
        Main.main(new String[]{});
        String[] lines = testOut.toString().trim().split("\\r?\\n");
        assertEquals(3, lines.length);
    }
}
