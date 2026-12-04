import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int m = sc.nextInt();
        int[] a = new int[n];
        int[] b = new int[n];
        int[] c = new int[m];
        int[] d = new int[m];
        int[] result = new int[n];

        for (int i = 0; i < n; i++) {
            a[i] = sc.nextInt();
            b[i] = sc.nextInt();
        }
        for (int i = 0; i < m; i++) {
            c[i] = sc.nextInt();
            d[i] = sc.nextInt();
        }

        for (int i = 0; i < n; i++) {
            int minDistance = Integer.MAX_VALUE;
            int checkpointIdx = 0;

            for (int j = 0; j < m; j++) {
                int distance = Math.abs(a[i] - c[j]) + Math.abs(b[i] - d[j]);
                if (distance < minDistance) {
                    minDistance = distance;
                    checkpointIdx = j;
                }
            }
            result[i] = checkpointIdx + 1;
        }

        for (int i = 0; i < n; i++) {
            System.out.println(result[i]);
        }
        sc.close();
    }

}
