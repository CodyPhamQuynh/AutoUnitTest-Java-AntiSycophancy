import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.InputMismatchException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class MainTest {

    @Test
    @DisplayName("[Checklist #1] Kiểm tra luồng chính với tập ký tự chung hợp lệ từ nhiều chuỗi S_i")
    public void testSolveMainFlowCommonCharacters() {
        String input = "3\ncbaa daacc acacac\n";
        InputStream inStream = new ByteArrayInputStream(input.getBytes());
        OutputStream outStream = new ByteArrayOutputStream();

        Main.InputReader in = new Main.InputReader(inStream);
        Main.OutputWriter out = new Main.OutputWriter(outStream);
        Main.CDubiousDocument solver = new Main.CDubiousDocument();
        solver.solve(1, in, out);
        out.close();

        String result = outStream.toString().trim();
        assertEquals("aac", result);
    }

    @Test
    @DisplayName("[Checklist #2] Kiểm tra trường hợp không có ký tự chung giữa các chuỗi S_i trả về chuỗi rỗng")
    public void testSolveNoCommonCharacters() {
        String input = "3\na aa b\n";
        InputStream inStream = new ByteArrayInputStream(input.getBytes());
        OutputStream outStream = new ByteArrayOutputStream();

        Main.InputReader in = new Main.InputReader(inStream);
        Main.OutputWriter out = new Main.OutputWriter(outStream);
        Main.CDubiousDocument solver = new Main.CDubiousDocument();
        solver.solve(1, in, out);
        out.close();

        String result = outStream.toString().trim();
        assertEquals("", result);
    }

    @Test
    @DisplayName("[Checklist #3] Kiểm tra giá trị biên tối thiểu của số lượng chuỗi n")
    public void testSolveMinN() {
        String input = "1\nabc\n";
        InputStream inStream = new ByteArrayInputStream(input.getBytes());
        OutputStream outStream = new ByteArrayOutputStream();

        Main.InputReader in = new Main.InputReader(inStream);
        Main.OutputWriter out = new Main.OutputWriter(outStream);
        Main.CDubiousDocument solver = new Main.CDubiousDocument();
        solver.solve(1, in, out);
        out.close();

        String result = outStream.toString().trim();
        assertEquals("abc", result);
    }

    @Test
    @DisplayName("[Checklist #4] Kiểm tra giá trị biên tối đa của số lượng chuỗi n")
    public void testSolveMaxN() {
        StringBuilder sb = new StringBuilder("50\n");
        for (int i = 0; i < 50; i++) {
            sb.append("a ");
        }
        sb.append("\n");

        InputStream inStream = new ByteArrayInputStream(sb.toString().getBytes());
        OutputStream outStream = new ByteArrayOutputStream();

        Main.InputReader in = new Main.InputReader(inStream);
        Main.OutputWriter out = new Main.OutputWriter(outStream);
        Main.CDubiousDocument solver = new Main.CDubiousDocument();
        solver.solve(1, in, out);
        out.close();

        String result = outStream.toString().trim();
        assertEquals("a", result);
    }

    @Test
    @DisplayName("[Checklist #5] Kiểm tra giá trị biên chiều dài tối thiểu của chuỗi S_i")
    public void testSolveMinStringLength() {
        String input = "2\na a\n";
        InputStream inStream = new ByteArrayInputStream(input.getBytes());
        OutputStream outStream = new ByteArrayOutputStream();

        Main.InputReader in = new Main.InputReader(inStream);
        Main.OutputWriter out = new Main.OutputWriter(outStream);
        Main.CDubiousDocument solver = new Main.CDubiousDocument();
        solver.solve(1, in, out);
        out.close();

        String result = outStream.toString().trim();
        assertEquals("a", result);
    }

    @Test
    @DisplayName("[Checklist #6] Kiểm tra giá trị biên chiều dài tối đa của chuỗi S_i")
    public void testSolveMaxStringLength() {
        char[] chars1 = new char[50];
        char[] chars2 = new char[50];
        java.util.Arrays.fill(chars1, 'x');
        java.util.Arrays.fill(chars2, 'x');
        String s1 = new String(chars1);
        String s2 = new String(chars2);

        String input = "2\n" + s1 + " " + s2 + "\n";
        InputStream inStream = new ByteArrayInputStream(input.getBytes());
        OutputStream outStream = new ByteArrayOutputStream();

        Main.InputReader in = new Main.InputReader(inStream);
        Main.OutputWriter out = new Main.OutputWriter(outStream);
        Main.CDubiousDocument solver = new Main.CDubiousDocument();
        solver.solve(1, in, out);
        out.close();

        String result = outStream.toString().trim();
        assertEquals(s1, result);
    }

    @Test
    @DisplayName("[Checklist #7] Kiểm tra ngoại lệ ký tự đầu vào không phải chữ cái thường tiếng Anh")
    public void testSolveInvalidCharacterException() {
        String input = "2\nA b\n";
        InputStream inStream = new ByteArrayInputStream(input.getBytes());
        OutputStream outStream = new ByteArrayOutputStream();

        Main.InputReader in = new Main.InputReader(inStream);
        Main.OutputWriter out = new Main.OutputWriter(outStream);
        Main.CDubiousDocument solver = new Main.CDubiousDocument();

        assertThrows(InputMismatchException.class, () -> {
            solver.solve(1, in, out);
        });
    }
}
