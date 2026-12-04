import java.util.*;

public class Main{
  public static void main(String[] args){
    Scanner sc = new Scanner(System.in);
    int D = sc.nextInt();
    int G = sc.nextInt();
    int[] p = new int[D];
    int[] c = new int[D];
    for(int i = 0; i < D; i++){
      p[i] = sc.nextInt();
      c[i] = sc.nextInt();
    }
    int min = Integer.MAX_VALUE;

    for(int i = 0; i < Math.pow(2, D); i++){
      int count = 0;
      int value = 0;
      int temp = 0;
      int incompleteMask = i;
      for(int j=0; j<D; j++){
        if((incompleteMask & 1) == 1){
          value += p[j] * (j + 1) * 100 + c[j];
          temp += p[j];
        }
        incompleteMask >>= 1;
      }

      if(value < G){
        int max_index = -1;
        for(int j = D - 1; j >= 0; j--){
          if((i & (1 << j)) == 0){
            max_index = j;
            break;
          }
        }
        if(max_index != -1){
          int remainder = G - value;
          int problemsNeeded = (remainder + (max_index + 1) * 100 - 1) / ((max_index + 1) * 100);
          if(problemsNeeded >= p[max_index]){
            continue;
          }
          temp += problemsNeeded;
        }
      }
      min = Math.min(temp, min);
    }

    System.out.println(min);
  }
}
