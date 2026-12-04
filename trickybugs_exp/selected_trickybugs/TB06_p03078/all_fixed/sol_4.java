import java.util.*;
import java.io.*;

public class Main {
    public static void main(String[] $) {
        int x=sc.nextInt();
        int y=sc.nextInt();
        int z=sc.nextInt();
        int k=sc.nextInt();
        long[] a=new long[x];
        long[] b=new long[y];
        long[] c=new long[z];
        for (int i = 0; i < x; i++) {
            a[i]=sc.nextLong();
        }
        for (int i = 0; i < y; i++) {  // fixed index bug in input
            b[i]=sc.nextLong();
        }
        for (int i = 0; i < z; i++) {  // fixed index bug in input
            c[i]=sc.nextLong();
        }
        PriorityQueue<Long> q=new PriorityQueue<>(Comparator.reverseOrder());
        PriorityQueue<Long> pq=new PriorityQueue<>(Comparator.reverseOrder());
        PriorityQueue<Long> ans=new PriorityQueue<>(Comparator.reverseOrder());
        for (int i = 0; i < x; i++) {
            for (int j = 0; j < y; j++) {
                q.add(a[i]+b[j]);
            }
        }
        if(k==x*y*z){
            for (Long l:q){
                for (int i = 0; i < z; i++) {
                    ans.add(c[i]+l);
                }
            }
        }else {
            Arrays.sort(c);
            while (pq.size()<k)pq.add(q.poll());
            for (Long l:pq){
                for (int i = 0; i < z; i++) {
                    ans.add(l+c[i]);
                }
            }
        }
        List<Long> result = new ArrayList<>();  // add values to a list for easier access
        for (int i = 0; i <k; i++) {
            result.add(ans.poll());
        }
        for (Long r : result) {  // print each value to the output
            out.println(r);
        }
        out.close();
    }

    static PrintWriter out = new PrintWriter(System.out);

    static class sc {
        static Scanner s = new Scanner(System.in);

        static String next() {
            return s.next();
        }

        static int nextInt() {
            return Integer.parseInt(s.next());
        }

        static long nextLong() {
            return Long.parseLong(s.next());
        }

        static double nextDouble() {
            return Double.parseDouble(s.next());
        }
    }
}
