import java.util.*;
public class Main {
  public static void main(String[] args) {
    Scanner sc = new Scanner(System.in);
    int N = sc.nextInt();
    String ans = "No";
    if (N % 4 == 0 || N % 7 == 0 || N % 11 == 0) {
      ans = "Yes";
    } else {
      for (int i = 0; 4 * i <= N; i++) {
        if ((N - 4 * i) % 7 == 0) {
          ans = "Yes";
          break;
        }
      }
    }
    System.out.println(ans);
  }
}
