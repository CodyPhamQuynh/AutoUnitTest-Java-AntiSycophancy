import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;

public class Main {

    public static void main(String[] args) {
        try{
            BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
            int Num = Integer.parseInt(br.readLine());
            String[] input = new String[Num];
            for(int i = 0 ; i < Num ; i++){
                input[i] = br.readLine();
            }
            HashMap<String, Integer> result = new HashMap<String, Integer>();
            HashMap<String, Integer> temp = new HashMap<String, Integer>();
            for(int i = 0 ; i < input[0].length() ; i++){
                String charString = Character.toString(input[0].charAt(i));
                result.put(charString, result.getOrDefault(charString, 0) + 1);
            }
            for(int i = 1 ; i < Num ; i++){
                temp.clear();
                for(int j = 0 ; j < input[i].length() ; j++){
                    String charString = Character.toString(input[i].charAt(j));
                    temp.put(charString, temp.getOrDefault(charString, 0) + 1);
                }
                result.replaceAll((k, v) -> Math.min(v, temp.getOrDefault(k, 0)));
            }
            StringBuilder sb = new StringBuilder();
            result.entrySet().stream()
                    .sorted((e1, e2) -> e1.getKey().compareTo(e2.getKey()))
                    .forEach(entry -> {
                        for (int i = 0; i < entry.getValue(); i++) {
                            sb.append(entry.getKey());
                        }
                    });
            System.out.println(sb.toString());
        }catch(Exception e){
            e.printStackTrace();
        }
    }

}
