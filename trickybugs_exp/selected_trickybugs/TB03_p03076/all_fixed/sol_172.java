import java.util.Scanner;

public class Main {
    public static void main(String[] args) {

        Scanner scan = new Scanner(System.in);
        int time[] = new int[5];
        for (int i = 0; i < 5; i++) {
            time[i] = scan.nextInt();
        }

        int latest = 0;
        for (int i = 1; i < 5; i++) {
            if (time[i] % 10 != 0 && (time[latest] % 10 > time[i] % 10 || time[latest] % 10 == 0)) {
                latest = i;
            }
        }

        int sum = 0;
        for (int i = 0; i < 5; i++) {
            if (i != latest) {
                sum += (int) (Math.ceil((double) time[i] / 10) * 10);
            } else {
                sum += time[i];
            }
        }

        System.out.println(sum);
        scan.close();
    }
}
