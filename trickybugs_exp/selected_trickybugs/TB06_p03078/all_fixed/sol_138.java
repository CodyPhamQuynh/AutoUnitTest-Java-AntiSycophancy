import java.util.*;

public class Main {
   public static void main(String[] args) {
	   
       Scanner sc = new Scanner(System.in);
       int X = sc.nextInt();
       int Y = sc.nextInt();
       int Z = sc.nextInt();
       int K = sc.nextInt();
       
       Long[] a = new Long[X];
       for (int i=0 ; i<X; i++) {
           a[i] = sc.nextLong();
       } 
       
       Long[] b = new Long[Y];
       for (int i=0 ; i<Y; i++) {
           b[i] = sc.nextLong();
       }
       
       Long[] c = new Long[Z];
       for (int i=0 ; i<Z; i++) {
           c[i] = sc.nextLong();
       } 
       
       List<Long> ab = new ArrayList<>();
       for (int i=0 ; i<X; i++) {
           for (int j=0 ; j<Y; j++) {
               ab.add(a[i]+b[j]);
           }
       }
       Collections.sort(ab, Collections.reverseOrder());
       
       List<Long> abc = new ArrayList<>();
       for (int i=0 ; i<Math.min(K, X*Y); i++) {
           for (int j=0 ; j<Z; j++) {
               abc.add(ab.get(i) + c[j]);
           }
       }
       Collections.sort(abc, Collections.reverseOrder());
       
       for (int i=0 ; i<K; i++) {
           System.out.println(abc.get(i));
       }
   }   
}
