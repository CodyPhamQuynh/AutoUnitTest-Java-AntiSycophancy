import java.util.*;

public class Main {
    public static void main(String args[]) {
        Scanner scan = new Scanner(System.in);
        int N = scan.nextInt();
        String[] L = new String[N];
        for (int i = 0; i < N; i++) {
            L[i] = scan.next();
        }
        scan.close();

        Map<Character, Integer> commonChars = new TreeMap<>();
        for (char c : L[0].toCharArray()) {
            if (commonChars.containsKey(c)) {
                commonChars.put(c, commonChars.get(c) + 1);
            } else {
                commonChars.put(c, 1);
            }
        }
        for (int i = 1; i < N; i++) {
            Map<Character, Integer> currentChars = new HashMap<>();
            for (char c : L[i].toCharArray()) {
                currentChars.put(c, currentChars.getOrDefault(c, 0) + 1);
            }
            Set<Character> commonSet = new HashSet<>(commonChars.keySet());
            for (char c : commonSet) {
                if (currentChars.containsKey(c)) {
                    commonChars.put(c, Math.min(commonChars.get(c), currentChars.get(c)));
                } else {
                    commonChars.remove(c);
                }
            }
        }

        StringBuilder resultL = new StringBuilder();
        for (char c : commonChars.keySet()) {
            for (int i = 0; i < commonChars.get(c); i++) {
                resultL.append(c);
            }
        }

        System.out.println(resultL.toString());
    }
}
