import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int D = sc.nextInt();
        int G = sc.nextInt();
        int[] p = new int[D];
        int[] c = new int[D];

        for (int i = 0; i < D; i++) {
            p[i] = sc.nextInt();
            c[i] = sc.nextInt();
        }

        int ans = Integer.MAX_VALUE;

        for (int mask = 0; mask < (1 << D); mask++) {
            int sum = 0;
            int num = 0;
            for (int j = 0; j < D; j++) {
                if ((mask & (1 << j)) != 0) {
                    sum += (j + 1) * 100 * p[j] + c[j];
                    num += p[j];
                }
            }
            if (sum >= G) {
                ans = Math.min(ans, num);
            } else {
                for (int j = D - 1; j >= 0; j--) {
                    if ((mask & (1 << j)) == 0) {
                        int diff = G - sum;
                        int problemsNeeded = (diff + (j + 1) * 100 - 1) / ((j + 1) * 100);
                        if (problemsNeeded >= p[j]) {
                            continue;
                        } else {
                            num += problemsNeeded;
                            ans = Math.min(ans, num);
                        }
                        break;
                    }
                }
            }
        }
        System.out.println(ans);
    }
}
