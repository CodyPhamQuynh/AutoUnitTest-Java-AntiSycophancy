import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int N, M;
        N = sc.nextInt();
        M = sc.nextInt();
        int s[] = new int[M];
        int c[] = new int[M];
        int a[] = new int[N];
        for (int i = 0; i < N; i++) {
            a[i] = -1;
        }

        for (int i = 0; i < M; i++) {
            s[i] = sc.nextInt() - 1;
            c[i] = sc.nextInt();
            if (N != 1 && s[i] == 0 && c[i] == 0) {
                System.out.println(-1);
                sc.close();
                return;
            }
            if (a[s[i]] != -1 && a[s[i]] != c[i]) {
                System.out.println(-1);
                sc.close();
                return;
            }
            a[s[i]] = c[i];
        }
        sc.close();
        if (N > 1 && a[0] == 0) {
            a[0] = 1;
        }
        for (int i = 0; i < N; i++) {
            if (a[i] == -1) {
                if (i == 0 && N > 1) {
                    a[i] = 1;
                } else {
                    a[i] = 0;
                }
            }
            System.out.print(a[i]);
        }
    }
}
