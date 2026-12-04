import java.io.OutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.stream.IntStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.util.Arrays;
import java.io.BufferedWriter;
import java.util.Collection;
import java.util.InputMismatchException;
import java.io.IOException;
import java.util.stream.Collectors;
import java.util.AbstractMap;
import java.util.stream.Stream;
import java.util.Map;
import java.util.Map.Entry;
import java.io.Writer;
import java.util.Optional;
import java.io.OutputStreamWriter;
import java.util.AbstractMap.SimpleEntry;
import java.io.InputStream;

/**
* Built using CHelper plug-in
* Actual solution is at the top
*/
public class Main {
   public static void main(String[] args) {
       InputStream inputStream = System.in;
       OutputStream outputStream = System.out;
       InputReader in = new InputReader(inputStream);
       OutputWriter out = new OutputWriter(outputStream);
       CDubiousDocument solver = new CDubiousDocument();
       solver.solve(1, in, out);
       out.close();
   }

   static class CDubiousDocument {
       public void solve(int testNumber, InputReader in, OutputWriter out) {
           int n = in.readInt();
           String[] s = in.readStringArray(n);

           int[] count = new int[26];
           Arrays.fill(count, 50);

           for(int i = 0; i < n; i++) {
               int[] currCount = new int[26];
               for(char c : s[i].toCharArray()) {
                   currCount[c - 'a']++;
               }
               for(int j = 0; j < 26; j++) {
                   count[j] = Math.min(count[j], currCount[j]);
               }
           }

           StringBuilder ans = new StringBuilder();
           for(int i = 0; i < 26; i++) {
               for(int j = 0; j < count[i]; j++) {
                   ans.append((char)(i + 'a'));
               }
           }
           out.printLine(ans.toString());
       }

   }

   static class InputReader {
       private InputStream stream;
       private byte[] buf = new byte[1024];
       private int curChar;
       private int numChars;
       private InputReader.SpaceCharFilter filter;

       public InputReader(InputStream stream) {
           this.stream = stream;
       }

       public String[] readStringArray(int size) {
           String[] array = new String[size];
           for (int i = 0; i < size; i++) {
               array[i] = readString();
           }
           return array;
       }

       public int read() {
           if (numChars == -1) {
               throw new InputMismatchException();
           }
           if (curChar >= numChars) {
               curChar = 0;
               try {
                   numChars = stream.read(buf);
               } catch (IOException e) {
                   throw new InputMismatchException();
               }
               if (numChars <= 0) {
                   return -1;
               }
           }
           return buf[curChar++];
       }

       public int readInt() {
           int c = read();
           while (isSpaceChar(c)) {
               c = read();
           }
           int sgn = 1;
           if (c == '-') {
               sgn = -1;
               c = read();
           }
           int res = 0;
           do {
               if (c < '0' || c > '9') {
                   throw new InputMismatchException();
               }
               res *= 10;
               res += c - '0';
               c = read();
           } while (!isSpaceChar(c));
           return res * sgn;
       }

       public String readString() {
           int c = read();
           while (isSpaceChar(c)) {
               c = read();
           }
           StringBuilder res = new StringBuilder();
           do {
               if (Character.isValidCodePoint(c)) {
                   res.appendCodePoint(c);
               }
               c = read();
           } while (!isSpaceChar(c));
           return res.toString();
       }

       public boolean isSpaceChar(int c) {
           if (filter != null) {
               return filter.isSpaceChar(c);
           }
           return isWhitespace(c);
       }

       public static boolean isWhitespace(int c) {
           return c == ' ' || c == '\n' || c == '\r' || c == '\t' || c == -1;
       }

       public interface SpaceCharFilter {
           public boolean isSpaceChar(int ch);

       }

   }

   static class OutputWriter {
       private final PrintWriter writer;

       public OutputWriter(OutputStream outputStream) {
           writer = new PrintWriter(new BufferedWriter(new OutputStreamWriter(outputStream)));
       }

       public OutputWriter(Writer writer) {
           this.writer = new PrintWriter(writer);
       }

       public void print(Object... objects) {
           for (int i = 0; i < objects.length; i++) {
               if (i != 0) {
                   writer.print(' ');
               }
               writer.print(objects[i]);
           }
       }

       public void printLine(Object... objects) {
           print(objects);
           writer.println();
       }

       public void close() {
           writer.close();
       }

   }
}
