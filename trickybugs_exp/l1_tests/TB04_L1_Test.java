import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

public class MainTest {

    private String runMainWithInput(String input) {
        ByteArrayInputStream in = new ByteArrayInputStream(input.getBytes());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        System.setIn(in);
        System.setOut(new PrintStream(out));

        Main.main(new String[]{});

        return out.toString().trim();
    }

    @Test
    @DisplayName("[Checklist #1] Kiểm tra giá trị biên tối thiểu của D")
    public void testMinD() {
        String input = "1 100\n1 100\n";
        String output = runMainWithInput(input);
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra giá trị biên tối đa của D")
    public void testMaxD() {
        String input = "10 100\n1 100\n1 100\n1 100\n1 100\n1 100\n1 100\n1 100\n1 100\n1 100\n1 100\n";
        String output = runMainWithInput(input);
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên tối thiểu của p_i")
    public void testMinPi() {
        String input = "1 100\n1 100\n";
        String output = runMainWithInput(input);
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên tối đa của p_i")
    public void testMaxPi() {
        String input = "1 10000\n100 100\n";
        String output = runMainWithInput(input);
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra giá trị biên tối thiểu của c_i và G")
    public void testMinCiAndG() {
        String input = "1 100\n1 100\n";
        String output = runMainWithInput(input);
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra giá trị biên tối đa của c_i")
    public void testMaxCi() {
        String input = "1 1000000\n1 1000000\n";
        String output = runMainWithInput(input);
        assertEquals("1", output);
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra tính toán tổng điểm cơ sở Base score")
    public void testBaseScoreCalculation() {
        String input = "2 300\n1 0\n1 0\n";
        String output = runMainWithInput(input);
        assertEquals("2", output);
    }

    @Test
    @DisplayName("[Checklist #8] Kiểm tra tính toán điểm thưởng hoàn thành Perfect bonuses")
    public void testPerfectBonuses() {
        String input = "1 500\n2 500\n";
        String output = runMainWithInput(input);
        assertEquals("2", output);
    }

    @Test
    @DisplayName("[Checklist #9] Kiểm tra mục tiêu đạt tổng điểm G hoặc lớn hơn")
    public void testTargetScoreG() {
        String input = "2 400\n1 0\n2 0\n";
        String output = runMainWithInput(input);
        assertEquals("2", output);
    }

    @Test
    @DisplayName("[Checklist #10] Kiểm tra tính chất bội số của 100 cho c_i và G")
    public void testMultipleOf100() {
        String input = "2 700\n2 300\n2 400\n";
        String output = runMainWithInput(input);
        assertEquals("3", output);
    }

    @Test
    @DisplayName("[Checklist #11] Kiểm tra trường hợp luôn đạt được mục tiêu G")
    public void testAlwaysAchieveGoal() {
        String input = "3 1000\n3 100\n3 200\n3 300\n";
        String output = runMainWithInput(input);
        assertEquals("4", output);
    }
}
