import java.io.OutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.PriorityQueue;
import java.util.Scanner;

/**
 * Built using CHelper plug-in
 * Actual solution is at the top
*/
public class Main {
    public static void main(String[] args) {
        InputStream inputStream = System.in;
        OutputStream outputStream = System.out;
        Scanner in = new Scanner(inputStream);
        PrintWriter out = new PrintWriter(outputStream);
        TaskD solver = new TaskD();
        solver.solve(1, in, out);
        out.close();
    }
    static class TaskD   {
        public void solve(int testNumber, Scanner in, PrintWriter out) {
            int X = in.nextInt();
            int Y = in.nextInt();
            int Z = in.nextInt();
            int K = in.nextInt();
            long A[] = new long[X];
            long B[] = new long[Y];
            long C[] = new long[Z];
            for (int i=0; i<X; i++) {
                A[i] = in.nextLong();
            }
            for (int i=0; i<Y; i++) {
                B[i] = in.nextLong();
            }
            for (int i=0; i<Z; i++) {
                C[i] = in.nextLong();
            }
            Arrays.sort(A);
            Arrays.sort(B);
            Arrays.sort(C);

            PriorityQueue<long[]> Q = new PriorityQueue<>((array1, array2)->Long.compare(array2[0], array1[0]));
            boolean visited[][][] = new boolean[X][Y][Z];

            long temp[] = {A[X-1]+B[Y-1]+C[Z-1], X-1, Y-1, Z-1};
            Q.add(temp);
            visited[X-1][Y-1][Z-1] = true;

            for (int i=0; i<K; i++) {
                temp = Q.poll();
                out.println(temp[0]);
                if(temp[1] > 0 && !visited[(int)temp[1]-1][(int)temp[2]][(int)temp[3]]){
                    long temp1[] = {A[(int)temp[1]-1]+B[(int)temp[2]]+C[(int)temp[3]], temp[1]-1, temp[2], temp[3]};
                    Q.add(temp1);
                    visited[(int)temp1[1]][(int)temp1[2]][(int)temp1[3]] = true;
                }
                if(temp[2] > 0 && !visited[(int)temp[1]][(int)temp[2]-1][(int)temp[3]]){
                    long temp2[] = {A[(int)temp[1]]+B[(int)temp[2]-1]+C[(int)temp[3]], temp[1], temp[2]-1, temp[3]};
                    Q.add(temp2);
                    visited[(int)temp2[1]][(int)temp2[2]][(int)temp2[3]] = true;
                }
                if(temp[3] > 0 && !visited[(int)temp[1]][(int)temp[2]][(int)temp[3]-1]){
                    long temp3[] = {A[(int)temp[1]]+B[(int)temp[2]]+C[(int)temp[3]-1], temp[1], temp[2], temp[3]-1};
                    Q.add(temp3);
                    visited[(int)temp3[1]][(int)temp3[2]][(int)temp3[3]] = true;
                }
            }
        }
    }
}
