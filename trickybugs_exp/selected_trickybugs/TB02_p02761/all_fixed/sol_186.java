import java.util.Arrays;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int m = sc.nextInt();
        
        int[] num = new int[n];
        Arrays.fill(num, -1);
        
        boolean flag = false;
        
        for (int i = 0; i < m; i++) {
            int s = sc.nextInt() - 1;
            int c = sc.nextInt();
            if (num[s] >= 0 && num[s] != c || c == 0 && (n > 1 ? s == 0 : false)) {
                flag = true;
                break;
            } else {
                num[s] = c;
            }
        }
        if (flag) {
            System.out.println(-1);
        } else {
            for (int i = 0; i < n; i++) {
                if (num[i] < 0) {
                    if (i == 0 && n > 1) {
                        num[i] = 1;
                    } else {
                        num[i] = 0;
                    }
                }
                System.out.print(num[i]);
            }
            System.out.println();
        }
    }
}
