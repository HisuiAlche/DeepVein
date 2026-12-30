package vein;
import java.util.*;
import java.io.*;
import java.nio.file.*;

/** Units in the wallet are integer values. All quantities and values must stay distinct. */
final class Chips {
    final boolean multi,auto;
    final String name,identity;
    final String[] ids;
    final int[] value,bets;
    final int initial,minimum;
    record Features(boolean exchange,boolean achievements,boolean rewards){}
    static final Features DEFAULT_FEATURES=new Features(true,true,true);
    static Features flags=DEFAULT_FEATURES;
    Chips(boolean multi,boolean auto,String name,SortedMap<Integer,String> map,int[] bets,int first){
        this.multi=multi;this.auto=multi&&auto;this.name=name;
        this.bets=bets;initial=first;minimum=Arrays.stream(bets).min().orElseThrow();
        value=map.keySet().stream().mapToInt(i->i).toArray();ids=map.values().toArray(String[]::new);
        identity=(multi?"D":"S")+map.toString();
    }
    static Chips single(String token){
        return new Chips(false,false,token,new TreeMap<>(Map.of(1,token)),Rules.BETS.clone(),1);
    }
    static final Chips DEFAULT=single("deepvein:token");
    int index(int amount){for(int i=0;i<bets.length;i++)if(bets[i]==amount)return i;return -1;}
    int migrate(String saved,int stake,int rate){
        if(saved.isEmpty())return !multi&&rate>=0&&rate<Rules.BETS.length?Rules.BETS[rate]:minimum;
        return identity.equals(saved)&&index(stake)>=0?stake:minimum;
    }
    static int positive(String k,String v)throws IOException{
        try{int n=Integer.parseInt(v);if(n>0)return n;}catch(NumberFormatException ignored){}
        throw new IOException(k+" must be an integer from 1 to 2147483647:  /  は1～2147483647の整数で指定してください: "+v);
    }
    static boolean flag(Map<String,String> m,String k,boolean fallback)throws IOException{
        String v=m.get(k);if(v==null)return fallback;
        if(!v.equalsIgnoreCase("true")&&!v.equalsIgnoreCase("false"))throw new IOException(k+" must be true or false /  は true / false を指定してください");
        return Boolean.parseBoolean(v);
    }
    static boolean id(String id){return id!=null&&id.length()<=256&&id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");}
    static final Set<String> known=Set.of("[economy]token","[economy]balls_per_stake","[economy]currency_mode","[economy]currency_name","[economy]auto_exchange",
        "[bet]allowed","[bet]default","[features]prize_exchange","[features]achievements","[features]achievement_rewards",
        "[challenge]kroon_percent","[spectator]radius","[spectator]display","[spectator]updates_per_second","[hall]celebration_radius",
        "[hall]notify_ten","[hall]reset_time","[hall]time_zone","[exchange]offer");
    static Chips parse(List<String> lines)throws IOException{
        flags=DEFAULT_FEATURES;String section="";
        var kv=new LinkedHashMap<String,String>();
        for(String raw:lines){
            String s=raw.replace("\uFEFF","").trim();
            if(s.isEmpty()||s.startsWith("#")||s.startsWith(";"))continue;
            if(s.startsWith("[")&&s.endsWith("]")){
                section=s;
                if(!s.equals("[currency]")&&known.stream().noneMatch(k->k.startsWith(s)))
                    System.err.println("[Deep Vein] Unknown section  / [Deep Vein] 未知の設定セクション "+s);
                continue;
            }
            String[] parts=s.split("=",2);String k=section+parts[0].trim();
            if(!known.contains(k)&&!section.equals("[currency]")){
                System.err.println("[Deep Vein] Unknown setting  / [Deep Vein] 未知の設定 "+k);continue;
            }
            if(section.equals("[exchange]"))continue;
            if(parts.length!=2||parts[1].isBlank())throw new IOException(k+" needs a value /  の値がありません");
            if(kv.putIfAbsent(k,parts[1].trim())!=null)throw new IOException(k+" is duplicated /  が重複しています");
        }
        flags=new Features(flag(kv,"[features]prize_exchange",true),
            flag(kv,"[features]achievements",true),flag(kv,"[features]achievement_rewards",true));
        boolean auto=flag(kv,"[economy]auto_exchange",true);
        String mode=kv.getOrDefault("[economy]currency_mode","single"),token=kv.get("[economy]token");
        if(mode.equals("single")){
            if(!id(token))throw new IOException("[economy]token missing or invalid / [economy]token が未指定または不正");
            return single(token);
        }
        if(!mode.equals("denomination"))throw new IOException("[economy]currency_mode must be single or denomination / [economy]currency_mode は single または denomination");
        var map=new TreeMap<Integer,String>();
        for(var e:kv.entrySet())if(e.getKey().startsWith("[currency]")){
            int v=positive(e.getKey(),e.getKey().substring(10));String id=e.getValue();
            if(!id(id)||map.containsKey(v)||map.containsValue(id))throw new IOException(e.getKey()+" invalid or duplicate ID/value:  /  IDまたは額面が不正・重複: "+id);
            map.put(v,id);
        }
        if(!map.containsKey(1))throw new IOException("[currency]1 required / [currency]1 は必須です");
        int prev=1;
        for(int v:map.keySet()){
            if(v%prev!=0)throw new IOException("[currency]"+v+" must be a multiple of "+prev+" / "+prev+" の整数倍にしてください");
            prev=v;
        }
        var list=new ArrayList<Integer>();
        for(String s:kv.getOrDefault("[bet]allowed","1").split(",",-1)){
            int v=positive("[bet]allowed",s.trim());
            if(!map.containsKey(v)||list.contains(v))throw new IOException("[bet]allowed invalid or duplicate:  / [bet]allowed 未登録または重複: "+v);
            list.add(v);
        }
        int[] allowed=list.stream().mapToInt(i->i).toArray();
        int first=positive("[bet]default",kv.getOrDefault("[bet]default",list.get(0).toString()));
        if(!list.contains(first))throw new IOException("[bet]default missing from allowed / [bet]default が allowed にありません");
        String label=kv.getOrDefault("[economy]currency_name","チップ");
        if(label.length()>64)throw new IOException("[economy]currency_name exceeds 64 characters / [economy]currency_name は64文字以内");
        return new Chips(true,auto,label,map,allowed,first);
    }

    // A plan contains only net changes by denomination. No real slot is touched on a failed plan.
    interface Accept {boolean test(long[] change);}
    boolean spend(long[] stock,int cost,boolean table,Accept fits){
        if(cost<=0)return false;
        long[] d=new long[value.length];
        int exact=Arrays.binarySearch(value,cost);
        if(!multi||!auto){
            int k=multi&&table?exact:0;
            if(k<0)return false;
            long quantity=cost/value[k];
            if(stock[k]<quantity)return false;
            d[k]=-quantity;return fits.test(d);
        }
        if(exact>=0&&stock[exact]>0){d[exact]=-1;if(fits.test(d))return true;d[exact]=0;}
        // Prefer the smallest larger coin. If its change cannot fit, try another source.
        for(int k=0;k<value.length;k++)if(value[k]>cost&&stock[k]>0){
            Arrays.fill(d,0);d[k]=-1;split(d,value[k]-(long)cost,k-1);
            if(fits.test(d))return true;
        }
        Arrays.fill(d,0);long need=cost;
        for(int k=value.length-1;k>=0;k--){
            long n=Math.min(stock[k],need/value[k]);d[k]=-n;need-=n*value[k];
        }
        if(need==0)return fits.test(d);
        // A non-denomination shop price may require payment plus change.
        for(int k=0;k<value.length;k++)if(stock[k]>-d[k]&&value[k]>need){
            long[] pay=d.clone();pay[k]--;split(pay,value[k]-need,k-1);
            if(fits.test(pay))return true;
        }
        return false;
    }
    void split(long[] d,long amount,int k){
        for(;k>=0;k--){d[k]+=amount/value[k];amount%=value[k];}
    }
    String stake(int n){return multi?"×"+n+"チップ1枚":n+"枚";}
}
