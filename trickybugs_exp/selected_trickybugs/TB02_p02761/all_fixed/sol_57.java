import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int N = sc.nextInt();
        int M = sc.nextInt();
        int s[] = new int[M];
        int c[] = new int[M];
        for (int i = 0; i < M; i++) {
            s[i] = sc.nextInt();
            c[i] = sc.nextInt();
        }
        int[] number = new int[N];
        Arrays.fill(number, -1);
        for (int i = 0; i < M; i++) {
            if (number[s[i] - 1] != -1 && number[s[i] - 1] != c[i]) {
                System.out.println(-1);
                return;
            }
            if (s[i] == 1 && c[i] == 0 && N != 1) {
                System.out.println(-1);
                return;
            }
            number[s[i] - 1] = c[i];
        }

        if (N > 1 && number[0] == 0) {
            System.out.println(-1);
            return;
        }

        int result = 0;
        for (int i = 0; i < N; i++) {
            if (number[i] == -1) {
                if (i == 0 && N > 1) {
                    result = 1;
                } else {
                    result = result * 10;
                }
            } else {
                result = result * 10 + number[i];
            }
        }
        System.out.println(result);
    }
}
