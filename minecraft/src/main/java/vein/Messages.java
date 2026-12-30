package vein;

import java.util.*;
import net.minecraft.network.chat.Component;

/** Retain the saved receipt format. Only translate known phrases, never item IDs or amounts. */
final class Messages {
    private static final Map<String,String> PHRASES=new LinkedHashMap<>();
    static {
        Lang.JA.entrySet().stream()
            .filter(e->e.getKey().startsWith("cabinet.")||Set.of("play.low_balance","play.equiv",
                "play.tokens_205","spin.chips_x","trade.base_chips","trade.mina_poster",
                "trade.pikke_plush","trade.mini_cabinet").contains(e.getKey()))
            .sorted(Comparator.comparingInt((Map.Entry<String,String> e)->e.getValue().length()).reversed())
            .forEach(e->PHRASES.put(e.getValue(),e.getKey()));
    }
    static Component render(String line){
        var result=Component.empty();
        int start=0;
        for(int i=0;i<line.length();){
            String match=null;
            for(String phrase:PHRASES.keySet()){
                if(line.startsWith(phrase,i)){match=phrase;break;}
            }
            if(match==null){i++;continue;}
            if(start<i)result.append(Component.literal(line.substring(start,i)));
            String key=PHRASES.get(match);
            if(key.equals("play.tokens_205")&&i>0&&line.charAt(i-1)=='1'&&(i==1||!Character.isDigit(line.charAt(i-2))))
                key="unit.token";
            result.append(Component.translatableWithFallback("message.deepvein."+key,Lang.EN.get(key)));
            start=i+=match.length();
        }
        if(start<line.length())result.append(Component.literal(line.substring(start)));
        return result;
    }
}
