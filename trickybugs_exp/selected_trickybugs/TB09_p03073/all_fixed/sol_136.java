import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        String a = scanner.next();
        int counter = 0;
        
        for (int i = 0; i < a.length(); i++) {
            if (i % 2 == 0 && a.charAt(i) == '1') {
                counter++;
            } else if (i % 2 == 1 && a.charAt(i) == '0') {
                counter++;
            }
        }
        System.out.println(Math.min(counter, a.length() - counter));
    }
}
