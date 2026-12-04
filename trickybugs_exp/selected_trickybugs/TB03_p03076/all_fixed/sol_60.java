import java.util.*;

public class Main{
  public static void main(String args[]) {
    Scanner sc = new Scanner(System.in);
    int min_n = 10, min_i = -1, sum = 0; // Changed min_n to 10
    int a[] = new int[5];
    for (int i = 0; i < 5; i++) {
      a[i] = sc.nextInt();
      if (a[i] % 10 < min_n && a[i] % 10 != 0) { // Removed condition i==0, as it's unnecessary and flawed
        min_n = a[i] % 10;
        min_i = i;
      }
    }
    for (int i = 0; i < 5; i++) {
      if (i == min_i) {
        sum += a[i];
      }
      else if (a[i] % 10 != 0){
        sum += a[i] + (10 - (a[i]%10));
      }
      else {
        sum += a[i];
      }
    }
    System.out.println(sum);
  }
}
