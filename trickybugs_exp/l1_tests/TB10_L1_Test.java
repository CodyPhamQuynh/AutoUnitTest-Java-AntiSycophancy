import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MainTest {

    private final InputStreamBackup standardIn = new InputStreamBackup(System.in);
    private final PrintStream standardOut = System.out;
    private ByteArrayOutputStream outputStreamCaptor;

    @BeforeEach
    public void setUp() {
        outputStreamCaptor = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outputStreamCaptor));
    }

    @AfterEach
    public void tearDown() {
        System.setIn(standardIn.in);
        System.setOut(standardOut);
    }

    private static class InputStreamBackup {
        private final java.io.InputStream in;
        public InputStreamBackup(java.io.InputStream in) {
            this.in = in;
        }
    }

    private void provideInput(String data) {
        ByteArrayInputStream testIn = new ByteArrayInputStream(data.getBytes());
        System.setIn(testIn);
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra tìm chi phí nhỏ nhất với luồng chính hợp lệ")
    public void testMainFlowValid() {
        String input = "3 70\n7 60\n1 80\n4 50\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("4", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra trường hợp không tìm thấy tuyến đường thỏa mãn thời gian T")
    public void testMainFlowTLE() {
        String input = "4 3\n1 1000\n2 4\n3 1000\n4 500\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("TLE", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên dưới của số lượng tuyến đường N")
    public void testBoundaryNMin() {
        String input = "1 100\n10 50\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("10", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên trên của số lượng tuyến đường N")
    public void testBoundaryNMax() {
        StringBuilder sb = new StringBuilder();
        int n = 100;
        int tLimit = 500;
        sb.append(n).append(" ").append(tLimit).append("\n");
        for (int i = 0; i < n; i++) {
            sb.append(i + 1).append(" ").append(100).append("\n");
        }
        provideInput(sb.toString());
        Main.main(new String[]{});
        assertEquals("1", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra điều kiện thời gian giới hạn T ở biên dưới")
    public void testBoundaryTMin() {
        String input = "2 1\n5 1\n10 2\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("5", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra điều kiện thời gian giới hạn T ở biên trên")
    public void testBoundaryTMax() {
        String input = "2 1000\n100 1000\n200 500\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("200", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra tổ hợp chi phí c_i và thời gian t_i tại giá trị biên nhỏ nhất")
    public void testCombinationMin() {
        String input = "1 1\n1 1\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("1", outputStreamCaptor.toString().trim());
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra tổ hợp chi phí c_i và thời gian t_i tại giá trị biên lớn nhất")
    public void testCombinationMax() {
        String input = "1 1000\n1000 1000\n";
        provideInput(input);
        Main.main(new String[]{});
        assertEquals("1000", outputStreamCaptor.toString().trim());
    }
}
