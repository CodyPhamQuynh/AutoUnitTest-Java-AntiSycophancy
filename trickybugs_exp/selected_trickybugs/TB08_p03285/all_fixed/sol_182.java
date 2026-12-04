import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        String ans = "No";
        for (int i = 0; i <= n / 4; i++) {
            if ((n - 4 * i) % 7 == 0) {
                ans = "Yes";
                break;
            }
        }
        System.out.println(ans);
        sc.close();
    }
}
