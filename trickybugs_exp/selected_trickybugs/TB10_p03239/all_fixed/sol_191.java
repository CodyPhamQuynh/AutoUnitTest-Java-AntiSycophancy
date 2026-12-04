import java.util.*;

public class Main {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int t = sc.nextInt();
        int[] cost = new int[n];
        int[] time = new int[n];
        for (int i = 0; i < n; i++) {
            cost[i] = sc.nextInt();
            time[i] = sc.nextInt();
        }
        int ans = -1;
        for (int i = 0; i < n; i++) {
            if (time[i] <= t && (ans == -1 || cost[i] < cost[ans])) {
                ans = i;
            }
        }
        if (ans != -1) {
            System.out.println(cost[ans]);
        } else {
            System.out.println("TLE");
        }
    }
}
