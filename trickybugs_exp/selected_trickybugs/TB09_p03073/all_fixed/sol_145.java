import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        
        String inputS = scanner.nextLine();

        scanner.close();
        
        int count0 = 0;
        int count1 = 0;
        
        for (int i = 0; i < inputS.length(); i++) {
            if (i % 2 == 0) {
                if (inputS.charAt(i) == '1') {
                    count0++;
                } else {
                    count1++;
                }
            } else {
                if (inputS.charAt(i) == '0') {
                    count0++;
                } else {
                    count1++;
                }
            }
        }
        
        System.out.println(Math.min(count0, count1));
    }
}
