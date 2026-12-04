import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int N = sc.nextInt();
        sc.nextLine(); // Consume the newline after the integer
        String[] s = new String[N];
        for (int i = 0; i < N; i++) {
            s[i] = sc.nextLine();
        }

        int[] count = new int[26];
        Arrays.fill(count, 50); // Initialize count with a large value
        for (int i = 0; i < N; i++) {
            int[] tempCount = new int[26];
            Arrays.fill(tempCount, 0);
            for (int j = 0; j < s[i].length(); j++) {
                tempCount[s[i].charAt(j) - 'a']++;
            }
            for (int j = 0; j < 26; j++) {
                count[j] = Math.min(count[j], tempCount[j]);
            }
        }

        StringBuilder result = new StringBuilder();
        for (int i = 0; i < 26; i++) {
            for (int j = 0; j < count[i]; j++) {
                result.append((char) (i + 'a'));
            }
        }
        System.out.println(result.toString());

        sc.close();
    }
}
