package vein;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Presentation only. Never set a server-wide language in the integrated server. */
final class Lang {
    private static final ThreadLocal<Boolean> JAPANESE=ThreadLocal.withInitial(()->false);
    static final Map<String,String> EN=load("en_us"), JA=load("ja_jp");
    private static final Map<String,String> INDEX=new HashMap<>();
    static {
        JA.forEach((key,text)->{
            if(key.startsWith("chapter.")){
                String[] lines=text.split("\\|"), english=EN.get(key).split("\\|");
                for(int i=0;i<lines.length;i++)INDEX.put(lines[i],english[i]);
            }else if(!key.startsWith("voice."))INDEX.putIfAbsent(text,EN.get(key));
        });
    }
    private static Map<String,String> load(String code){
        Map<String,String> values=new LinkedHashMap<>();
        try(var reader=new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(Lang.class.getResourceAsStream("/vein/lang/"+code+".tsv")),StandardCharsets.UTF_8))){
            for(String line;(line=reader.readLine())!=null;){
                int tab=line.indexOf('\t');
                values.put(line.substring(0,tab),line.substring(tab+1).replace("\\s"," "));
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        return Collections.unmodifiableMap(values);
    }
    static boolean select(String code){
        boolean next="ja_jp".equalsIgnoreCase(code);
        if(ja()==next)return false;
        JAPANESE.set(next);
        return true;
    }
    static boolean ja(){return JAPANESE.get();}
    static String get(String key){
        String english=EN.getOrDefault(key,"—");
        return ja()?JA.getOrDefault(key,english):english;
    }
    static String voice(int id){return get("voice."+id);}
    // Existing immutable scene tables retain their original values across switches.
    static String local(String value){return ja()?value:INDEX.getOrDefault(value,value);}
    static String currency(String value){
        return value.equals("チップ")||value.equals("試遊用トークン")||value.equals("INI エラー")?local(value):value;
    }
    static String summary(String value){
        if(ja()||INDEX.containsKey(value))return local(value);
        // Machine and RelayState retain their original status strings for old snapshots.
        if(value.startsWith("星脈RUSH 終了"))return value.replace("星脈RUSH 終了  •  ",local("星脈RUSH 終了  •  ")).replace("連",local("連"));
        if(value.endsWith("ハズレ")){
            int slash=value.indexOf('/');
            return slash<0?local("ハズレ"):local(value.substring(0,slash).strip())+" / "+local("ハズレ");
        }
        return value.replace("大当り  +",local("大当り  +")).replace("大当り  ＋",local("大当り  ＋"))
            .replace("玉",local(" 玉")).replace("星脈RUSH",local("星脈RUSH")).replace("通常へ",local("通常へ"));
    }
    static String units(long n,String singular,String plural){
        return n+get(Math.abs(n)==1?singular:plural);
    }
    static String spins(String value){return value+get(value.equals("1")?"unit.spin":"play.spins");}
    static String tokens(long n){return units(n,"unit.token","play.tokens_205");}
    static String balls(long n){return units(n,"unit.ball","story.balls");}
    static String price(Machine m){return ja()?m.price():physical(m,m.stake);}
    static String physical(Machine m,long n){
        if(ja())return m.physical(n);
        return m.multi?get("price.multi").formatted(m.stake,n/m.stake):tokens(n);
    }
    static String amount(Machine m,long n){
        return ja()?m.amount(n):m.multi?units(n,"unit.chip","trade.base_chips"):tokens(n);
    }
    static String cost(Prizes.State s,long n){
        return ja()?s.cost(n):s.multi()?units(n,"unit.chip","trade.base_chips"):tokens(n);
    }
}
