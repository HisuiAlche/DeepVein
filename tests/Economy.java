package vein;
import java.util.*;
import java.nio.file.*;
import java.io.*;
class Economy {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static class Account {
        int credit;
        Account(int n){credit=n;}
        boolean take(int n){if(credit<n)return false;credit-=n;return true;}
        Machine machine(int stake,int seed){
            Machine m=new Machine(seed);m.stake=stake;
            m.ledger=new Rules.Ledger(stake,this::take,n->credit+=n);
            return m;
        }
    }
    static void rights() throws Exception{
        UUID owner=UUID.randomUUID(),other=UUID.randomUUID();
        for(int i=0;i<8;i++)check(Rules.manager(owner,(i&4)!=0?owner:other,(i&2)!=0,(i&1)!=0)==(i==6),"permission "+i);
        check(!Rules.manager(null,owner,true,false),"orphan");
        Path dir=Files.createTempDirectory("vein"),p=dir.resolve("test.ini");
        try{
            var cfg=Rules.load(p);var c=cfg.chips();
            check(!c.multi&&!c.auto&&c.initial==1&&cfg.unit()==75&&cfg.token().equals("deepvein:token"),"initial");
            check(Arrays.equals(c.bets,new int[]{1,2,5,10})&&Chips.flags.equals(new Chips.Features(true,true,true)),"defaults");
            check(Rules.read(p).equals(c.ids[0])&&Files.readString(p).equals(Rules.defaultIni()),"reopen");
            check(c.migrate("",0,2)==5&&c.migrate(c.identity,10,0)==10,"single saved stake");
            String multi="""
                [economy]
                currency_mode=denomination
                auto_exchange=true
                [currency]
                1=sample:bronze
                8=sample:silver
                64=sample:gold
                [bet]
                allowed=1,8,64
                default=8
                [features]
                prize_exchange=false
                [unused]
                option=true
                """;
            Files.writeString(p,multi);
            var coins=Rules.load(p).chips();
            check(coins.multi&&coins.auto&&coins.initial==8&&coins.migrate("",0,2)==1&&coins.migrate(coins.identity,64,2)==64,"multi");
            check(Rules.load(p).chips().identity.equals(coins.identity)&&Files.readString(p).equals(multi)&&
                Chips.flags.equals(new Chips.Features(false,true,true)),"independent flags, unknown key, reload");
            Files.writeString(p,"\ufeff[economy]\r\ntoken = mymod:coin_gold\r\n");
            String old=Files.readString(p);
            check(Rules.read(p).equals("mymod:coin_gold")&&old.equals(Files.readString(p))&&Chips.flags.equals(Chips.DEFAULT_FEATURES),"preserve old INI");
            check(Rules.load(p).unit()==75,"legacy INI");
            for(int unit:new int[]{50,75,150}){
                Files.writeString(p,"[economy]\ntoken=x:y\nballs_per_stake="+unit);
                check(Rules.load(p).unit()==unit,"custom exchange");
            }
            for(String bad:new String[]{"","51","100","0","-75","75\nballs_per_stake=50"}){
                Files.writeString(p,"[economy]\ntoken=x:y\nballs_per_stake="+bad);
                try{Rules.load(p);throw new AssertionError("bad exchange");}catch(IOException expected){}
            }
            for(String invalid:new String[]{"","[economy]\ntoken=dased","[economy]\ntoken=bad token:coin","[economy]\ntoken=a:b\ntoken=a:c"}){
                Files.writeString(p,invalid);
                try{Rules.read(p);throw new AssertionError("bad ini");}catch(IOException good){}
            }
        }finally{Files.deleteIfExists(p);Files.delete(dir);}
        System.out.println("Permissions 8/8 + orphan. INI defaults, external token, invalid entries OK");
    }
    static void money(){
        int plays=0,hits=0,pending=0;
        for(int bet:Rules.BETS){
            Account empty=new Account(bet-1);
            Machine e=empty.machine(bet,46);e.fire();
            check(e.spins==0&&e.stock.isEmpty()&&empty.credit==bet-1,"insufficient funds");
            for(int n=0;n<4000;n++){
                Account a=new Account(200);Machine m=a.machine(bet,n*13);
                m.setting=1+n%6;
                m.fire();for(int j=0;j<6;j++)m.queue();
                check(m.spins==1&&m.stock.size()==4&&a.credit==200-bet*5,"overbooking");
                int paid=0,limit=n%45;
                for(int j=0;j<limit&&m.busy();j++){
                    if(m.phase==Machine.Phase.ROUND&&j==limit-1){m.award();break;}
                    Verify.step(m);
                }
                var all=new Machine(n*13);all.setting=m.setting;
                for(int j=0;j<m.spins;j++){
                    var t=all.draw();plays++;
                    if(t.hit()){hits++;paid+=2*bet*((t.digit()==7||t.upgrade()||t.rush())?10:3);}
                }
                if(!m.parked.isEmpty())pending++;
                m.ledger.close();m.ledger.close();m.ledger.settle();
                check(a.credit==200-bet*m.spins+paid,"settlement "+n);
                check(!m.ledger.reserve(),"closed");
            }
        }
        check(pending>0&&hits>0,"coverage");
        System.out.println(plays+" started, "+hits+" hits, "+pending+" ST parked exits. 16000 closes + retries balanced");
    }
    static void controls(){
        Machine m=new Machine(12);m.mount();m.remote=i->{throw new AssertionError("unexpected send");};
        for(int i:new int[]{'D','S','X','R','T',27})m.command(i);
        check(m.view==null&&m.menu==0&&m.speed==0,"demo isolation");
        for(int i:new int[]{1,2,3,4,5,6}){
            m.setting=i;int hits=0;
            for(int j=0;j<200000;j++)if(m.draw().hit())hits++;
            check(Math.abs(200000./hits-Rules.ODDS[i-1])<2,"odds");
            System.out.println("Setting "+i+" hits "+hits+"/200000");
        }
    }
    public static void main(String[] args)throws Exception{rights();money();controls();}
}
