import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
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
    @DisplayName("[Checklist #1] Kiểm tra tìm số khác biệt khi B khác A và C")
    public void testFindDifferentNumberWhenBDiffer() {
        String input = "5 7 5";
        provideInput(input);
        
        Main.main(new String[0]);
        
        String output = testOut.toString().trim();
        assertEquals("7", output);
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra tìm số khác biệt khi C khác A và B")
    public void testFindDifferentNumberWhenCDiffer() {
        String input = "1 1 7";
        provideInput(input);
        
        Main.main(new String[0]);
        
        String output = testOut.toString().trim();
        assertEquals("7", output);
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra tìm số khác biệt khi A khác B và C với giá trị âm biên dưới")
    public void testFindDifferentNumberWhenADifferBoundary() {
        String input = "-100 100 100";
        provideInput(input);
        
        Main.main(new String[0]);
        
        String output = testOut.toString().trim();
        assertEquals("-100", output);
    }
}
