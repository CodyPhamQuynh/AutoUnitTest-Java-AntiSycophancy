import java.util.*;

public class Main{
  public static void main(String[] args){
    Scanner sc = new Scanner(System.in);

    String TILES = sc.next();
    int sum = 0;

    char axis = TILES.charAt(0);
    char next;
    if(axis == '0'){
      next = '1';
    }else{
      next = '0';
    }

    for(int i=1;i<TILES.length();i++){
      if(TILES.charAt(i) != next){
        sum+=1;
      }
      if(next == '0'){
        next = '1';
      }else{
        next ='0';
      }
    }
    if(sum > TILES.length()-sum){
      sum = TILES.length()-sum;
    }
    System.out.println(sum);
  }
}
