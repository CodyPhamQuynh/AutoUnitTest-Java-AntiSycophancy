import java.util.Scanner;

public class Main{
    public static void main(String[] args) {
        Scanner sc=new Scanner(System.in);
        int D=sc.nextInt();
        int G=sc.nextInt();
        int[][] prob=new int[D][2];
        int[] fills=new int[D];

        for(int i=0; i<D; i++) {
            prob[i][0]=sc.nextInt();
            prob[i][1]=sc.nextInt();
        }

        int solves=Integer.MAX_VALUE;

        for(int i=0; i<(1<<D); i++) {
            int tmp_sum=0;
            int tmp_solve=0;
            for(int j=0; j<D; j++) {
                if((i>>j&1) == 1) {
                    tmp_sum += prob[j][0]*(j+1)*100 + prob[j][1];
                    tmp_solve += prob[j][0];
                }
            }
            if (tmp_sum >= G) {
                solves = Math.min(solves, tmp_solve);
            } else {
                for (int j=D-1; j>=0; j--) {
                    if ((i>>j&1) != 1) {
                        int remaining = G - tmp_sum;
                        int problems_needed = (remaining + (j+1) * 100 - 1) / ((j+1) * 100);
                        if (problems_needed >= prob[j][0]) {
                            break;
                        }
                        tmp_solve += problems_needed;
                        tmp_sum += problems_needed * (j+1) * 100;
                        if (tmp_sum >= G) {
                            solves = Math.min(solves, tmp_solve);
                            break;
                        }
                    }
                }
            }
        }
        System.out.println(solves);
    }
}
