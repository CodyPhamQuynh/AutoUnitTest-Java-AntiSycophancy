import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int N = sc.nextInt();
        sc.close();

        final int cake = 4;
        final int donut = 7;

        boolean result = canBuyCakesAndDonuts(N, cake, donut);
        
        if(result) {
            System.out.println("Yes");
        } else {
            System.out.println("No");
        }
    }

    public static boolean canBuyCakesAndDonuts(int N, int cakePrice, int donutPrice) {
        for(int cakes = 0; cakes <= N/cakePrice; cakes++) {
            for(int donuts = 0; donuts <= N/donutPrice; donuts++) {
                if(cakePrice * cakes + donutPrice * donuts == N) {
                    return true;
                }
            }
        }
        return false;
    }
}
