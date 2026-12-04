import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);
        int X = sc.nextInt();
        int Y = sc.nextInt();
        int Z = sc.nextInt();
        int K = sc.nextInt();
        
        long[] A = new long[X];
        long[] B = new long[Y];
        long[] C = new long[Z];
        
        for(int i = 0; i < X; i++){
            A[i] = sc.nextLong();
        }
        
        for(int i = 0; i < Y; i++){
            B[i] = sc.nextLong();
        }
        
        for(int i = 0; i < Z; i++){
            C[i] = sc.nextLong();
        }        
        
        reverseSort(A);
        reverseSort(B);
        reverseSort(C);

        PriorityQueue<int[]> queue = new PriorityQueue<int[]>(new Comparator<int[]>(){
            @Override
            public int compare(int[] o1, int[] o2){
                long sum1 = A[o1[0]] + B[o1[1]] + C[o1[2]];
                long sum2 = A[o2[0]] + B[o2[1]] + C[o2[2]];
                if (sum1 < sum2) {
                    return 1;
                } else if (sum1 > sum2) {
                    return -1;
                } else {
                    return 0;
                }
            }
        });
        
        Set<String> isDone = new HashSet<>();
        queue.add(new int[]{0, 0, 0});
        isDone.add("0_0_0");

        long[] ans = new long[K];
        for(int i = 0; i < K; i++){
            int[] cp = queue.poll();
            int Ai = cp[0];
            int Bi = cp[1];
            int Ci = cp[2];
            
            ans[i] = A[Ai] + B[Bi] + C[Ci];

            if( Ai+1 < X && !isDone.contains((Ai+1) + "_" + Bi + "_" + Ci )) {                
                queue.add(new int[]{Ai+1, Bi, Ci});
                isDone.add((Ai+1) + "_" + Bi + "_" + Ci);
            }
            
            if( Bi+1 < Y && !isDone.contains(Ai + "_" + (Bi+1) + "_" + Ci)) {                             
                queue.add(new int[]{Ai, Bi+1, Ci});
                isDone.add(Ai + "_" + (Bi+1) + "_" + Ci);
            }
            
            if( Ci+1 < Z && !isDone.contains(Ai + "_" + Bi + "_" + (Ci+1))) {                             
                queue.add(new int[]{Ai, Bi, Ci+1});
                isDone.add(Ai + "_" + Bi + "_" + (Ci+1));
            }            
        }
        
        for(long i : ans){
            System.out.println(i);
        }
        
    }
    
    static void reverseSort(long[] L){
        Arrays.sort(L);
        int len = L.length;
        for(int i = 0; i < len/2; i++){
            long tmp = L[i];
            L[i] = L[len-1-i];
            L[len-1-i] = tmp;
        }
    }
}
