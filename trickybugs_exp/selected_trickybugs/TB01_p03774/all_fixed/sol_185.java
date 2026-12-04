import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Scanner scan = new Scanner(System.in);

        int N = scan.nextInt();
        int M = scan.nextInt();
        int a[] = new int[N];
        int b[] = new int[N];
        int c[] = new int[M];
        int d[] = new int[M];
        
        for(int i=0;i<N;i++){
            a[i] = scan.nextInt();
            b[i] = scan.nextInt();
        }
        
        for(int i=0;i<M;i++){
            c[i] = scan.nextInt();
            d[i] = scan.nextInt();
        }
        
        for(int i=0;i<N;i++){
            int minDistance = Integer.MAX_VALUE;
            int nearestCheckpoint = -1;
            for(int j=0;j<M;j++){
                int distance = Math.abs(a[i]-c[j])+Math.abs(b[i]-d[j]);
                if(distance < minDistance){
                    minDistance = distance;
                    nearestCheckpoint = j;
                }
            }
            System.out.println(nearestCheckpoint+1);
        }  
    }
}
