import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.util.Scanner;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class MainTest {

    @Test
    @DisplayName("[Checklist #1] Kiểm tra tính tổng độ ngon của ba bánh từ ba loại nến khác nhau theo thứ tự giảm dần")
    public void testTaskDSolve_Checklist1() {
        String input = "2 2 2 8\n4 6\n1 5\n3 8\n";
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintWriter out = new PrintWriter(outContent);
        Scanner in = new Scanner(input);

        Main.TaskD solver = new Main.TaskD();
        solver.solve(1, in, out);
        out.flush();

        String expected = "19\n17\n15\n14\n13\n12\n10\n8\n";
        assertEquals(expected.replace("\r\n", "\n"), outContent.toString().replace("\r\n", "\n"));
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra giá trị biên dưới cho kích thước mảng X, Y, Z và số lượng K")
    public void testTaskDSolve_Checklist2() {
        String input = "1 1 1 1\n1\n1\n1\n";
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintWriter out = new PrintWriter(outContent);
        Scanner in = new Scanner(input);

        Main.TaskD solver = new Main.TaskD();
        solver.solve(1, in, out);
        out.flush();

        String expected = "3\n";
        assertEquals(expected.replace("\r\n", "\n"), outContent.toString().replace("\r\n", "\n"));
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên trên cho K bị giới hạn bởi min(3 000, X * Y * Z)")
    public void testTaskDSolve_Checklist3() {
        StringBuilder sb = new StringBuilder();
        sb.append("2 2 2 5\n");
        sb.append("1 2\n");
        sb.append("3 4\n");
        sb.append("5 6\n");

        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintWriter out = new PrintWriter(outContent);
        Scanner in = new Scanner(sb.toString());

        Main.TaskD solver = new Main.TaskD();
        solver.solve(1, in, out);
        out.flush();

        String expected = "12\n11\n11\n10\n10\n";
        assertEquals(expected.replace("\r\n", "\n"), outContent.toString().replace("\r\n", "\n"));
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên cực đại cho độ ngon A_i, B_i, C_i")
    public void testTaskDSolve_Checklist4() {
        String input = "1 1 1 1\n10000000000\n10000000000\n10000000000\n";
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintWriter out = new PrintWriter(outContent);
        Scanner in = new Scanner(input);

        Main.TaskD solver = new Main.TaskD();
        solver.solve(1, in, out);
        out.flush();

        String expected = "30000000000\n";
        assertEquals(expected.replace("\r\n", "\n"), outContent.toString().replace("\r\n", "\n"));
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra tổ hợp điều kiện chéo với nhiều giá trị độ ngon trùng lặp")
    public void testTaskDSolve_Checklist5() {
        String input = "3 3 3 5\n1 10 100\n2 20 200\n1 10 100\n";
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintWriter out = new PrintWriter(outContent);
        Scanner in = new Scanner(input);

        Main.TaskD solver = new Main.TaskD();
        solver.solve(1, in, out);
        out.flush();

        String expected = "400\n310\n310\n301\n301\n";
        assertEquals(expected.replace("\r\n", "\n"), outContent.toString().replace("\r\n", "\n"));
    }
}
