import java.util.Scanner;
public class Main {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int N = sc.nextInt();
        int T = sc.nextInt();

        int[] c = new int[N];
        int[] t = new int[N];

        for(int i=0; i<N; i++) {
            c[i] = sc.nextInt();
            t[i] = sc.nextInt();
        }

        int cmin = Integer.MAX_VALUE; // Initialize cmin to the maximum possible value
        boolean routeExists = false; // Initialize a flag to track if a valid route exists

        for(int j=0; j<N; j++) {
            if(t[j] <= T) {
                routeExists = true; // Set flag to true if a valid route is found
                if(c[j] < cmin) {
                    cmin = c[j];
                }
            }
        }

        if(routeExists) {
            System.out.println(cmin);
        } else {
            System.out.println("TLE");
        }
    }
}
