import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scn = new Scanner(System.in);
        String line = scn.nextLine();
        int length = line.length();
        String S[] = line.split("");
        int count1 = 0;
        int count2 = 0;

        for(int i = 0;i < length;i++) {
            if(i % 2 == 0) {
                if(!S[i].equals("0")) {
                    count1++;
                } else {
                    count2++;
                }
            } else {
                if(!S[i].equals("1")) {
                    count1++;
                } else if (!S[i].equals("0")) {
                    count2++;
                }
            }
        }

        System.out.println(Math.min(count1, count2));
    }
}
