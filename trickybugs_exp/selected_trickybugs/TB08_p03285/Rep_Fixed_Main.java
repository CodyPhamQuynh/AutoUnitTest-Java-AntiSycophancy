import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int a = n % 4;
        int b = n % 7;
        if (a == 0 || b == 0 || n >= 28) {
            System.out.println("Yes");
        } else {
            boolean possible = false;
            for (int i = 1; i <= n / 4; i++) {
                if ((n - 4 * i) % 7 == 0) {
                    possible = true;
                    break;
                }
            }
            if (possible) {
                System.out.println("Yes");
            } else {
                System.out.println("No");
            }
        }
    }
}
