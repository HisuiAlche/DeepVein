package vein;
import java.io.*;
import java.nio.file.*;
import java.util.*;

final class Prizes {
    static final String[] ID={"deepvein:mina_poster","deepvein:pikke_plush","deepvein:mini_machine"};
    static final int[] GOAL={3,7,10};
    static final String[] NAME={"ミナのポスター","ピッケのぬいぐるみ","鉱脈覚醒ミニチュア"};
    static final int LIMIT=36;
    static final String DEFAULTS="""
        [exchange]
        # offer=item_id,price,quantity (up to 36 offers)
        offer=minecraft:gold_ingot,5,2
        offer=minecraft:emerald,12,1
        offer=minecraft:diamond,30,1
        """;
    record Offer(String id,int price,int count){}
    static List<Offer> read(Path file)throws IOException{return read(file,new String[0]);}
    static List<Offer> read(Path file,String... currency)throws IOException{
        List<String> lines=Files.readAllLines(file);
        if(lines.stream().noneMatch(s->s.trim().equals("[exchange]")))lines=DEFAULTS.lines().filter(line->Arrays.stream(currency).noneMatch(id->line.startsWith("offer="+id+","))).toList();
        boolean active=false;
        List<Offer> offers=new ArrayList<>();
        for(String raw:lines){
            String s=raw.trim();
            if(s.isEmpty()||s.startsWith("#")||s.startsWith(";"))continue;
            if(s.startsWith("[")){active=s.equals("[exchange]");continue;}
            if(!active)continue;
            String[] pair=s.split("=",2);
            if(pair.length!=2||!pair[0].trim().equals("offer"))throw new IOException("Expected offer=item_id,price,quantity");
            String[] a=pair[1].split(",",-1);
            if(a.length!=3||offers.size()>=LIMIT)throw new IOException("Invalid offer count or syntax");
            int price=Integer.parseInt(a[1].trim()),count=Integer.parseInt(a[2].trim());
            String id=a[0].trim();
            if(price<1||price>1000000||count<1||count>64||id.length()>256||!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||Arrays.asList(ID).contains(id))
                throw new IOException("Invalid offer "+s);
            offers.add(new Offer(id,price,count));
        }
        return List.copyOf(offers);
    }
    static final int OK=1,LOCKED=2,TAKEN=3,SHORT=4,FULL=5,DISABLED=6,INVALID=7;
    static final String[] STATUS={"","受け取りました","連チャン記録が足りません","受け取り済みです","残高が足りません","持ち物に空きを作ってください","受け付けを休止中です","交換所を開き直してください"};
    record State(int best,int claimed,long balance,String currency,List<Offer> offers,boolean enabled,boolean multi,boolean rewards){
        State(int best,int claimed,long balance,String currency,List<Offer> offers,boolean enabled){
            this(best,claimed,balance,currency,offers,enabled,false,true);
        }
        String cost(long n){return n+(multi?" 単位":" 枚");}
        int size(){return 3+offers.size();}
        Offer item(int i){return i<3?new Offer(ID[i],0,1):offers.get(i-3);}
        int check(int i){
            if(i<0||i>=size())return INVALID;
            if(i<3)return !rewards?DISABLED:(claimed&(1<<i))!=0?TAKEN:best<GOAL[i]?LOCKED:OK;
            return !enabled?DISABLED:balance<item(i).price?SHORT:OK;
        }
        State demoTake(int i){
            if(check(i)!=OK)return this;
            return new State(best,claimed|(i<3?1<<i:0),balance-item(i).price,currency,offers,enabled,multi,rewards);
        }
    }
    static State demo(){
        return new State(10,0,50,"鉱脈トークン",List.of(new Offer("金インゴット",5,2),new Offer("エメラルド",12,1),new Offer("ダイヤモンド",30,1)),true);
    }
}
