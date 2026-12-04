import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int m = sc.nextInt();
        int[][] array = new int[n][2];
        int[][] arrayC = new int[m][2];
        for (int i=0; i<n; i++) {
            array[i][0] = sc.nextInt();
            array[i][1] = sc.nextInt();
        }
        for (int i=0; i<m; i++) {
            arrayC[i][0] = sc.nextInt();
            arrayC[i][1] = sc.nextInt();
        }
        for (int i=0; i<n; i++) {
            int x = array[i][0];
            int y = array[i][1];
            int min = Integer.MAX_VALUE;
            int minP = 0;
            for (int j=0; j<m; j++) {
                int distance = Math.abs(arrayC[j][0] - x) + Math.abs(arrayC[j][1] - y);
                if (distance < min) {
                    min = distance;
                    minP = j+1;
                }
            }
            System.out.println(minP);
        }

    }
}
