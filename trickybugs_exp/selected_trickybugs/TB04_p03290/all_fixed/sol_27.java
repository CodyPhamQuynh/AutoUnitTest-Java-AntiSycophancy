import java.util.Scanner;

public class Main {

    static int D;
    static int G;
    static int[] p;
    static int[] c;
    static int ans = Integer.MAX_VALUE;

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        D = sc.nextInt();
        G = sc.nextInt();
        p = new int[D];
        c = new int[D];

        for (int i = 0; i < D; i++) {
            p[i] = sc.nextInt();
            c[i] = sc.nextInt();
        }

        for (int mask = 0; mask < (1 << D); mask++) {
            int score = 0;
            int solved = 0;
            int restMax = -1;

            for (int i = 0; i < D; i++) {
                if (((mask >> i) & 1) == 1) {
                    score += 100 * (i + 1) * p[i] + c[i];
                    solved += p[i];
                } else {
                    restMax = i;
                }
            }

            if (score < G) {
                int s = (restMax + 1) * 100;
                int need = (G - score + s - 1) / s; 
                if (need >= p[restMax]) {
                    continue;
                }
                solved += need;
            }

            ans = Math.min(ans, solved);
        }

        System.out.println(ans);
    }
}
