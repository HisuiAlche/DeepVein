package vein;
import java.util.*;
import static vein.Machine.Phase.*;
public class Promotion {
    static void ok(boolean x,String tag){if(!x)throw new AssertionError(tag);}
    static void sample(){
        var a=new Machine(123444);var b=new Machine(123444);a.setting=b.setting=6;
        int wins=0,shown=0,events=0,promoted=0,ten=0,rush=0;
        while(wins<100000){
            var t=a.draw();ok(t.equals(b.draw()),"presentation must not consume draw RNG");
            if(!t.hit())continue;
            wins++;a.run=t;a.plan();
            if(t.rushIn())rush++;
            if(Rules.rounds(t)==10)ten++;
            if(t.digit()==7)ok(!a.battle,"7 must announce 10R");
            if(Rules.rounds(t)==3||a.late)shown++;
            if(a.battle)events++;
            if(a.late){ok(t.rushIn()&&Rules.rounds(t)==10&&a.battle,"hidden prize");promoted++;}
        }
        System.out.printf(Locale.ROOT,"First wins %d, ten %d, rush %d, shown 3R %d, events %d (%.3f%%), successes %d (%.3f%%)%n",wins,ten,rush,shown,events,events*100./shown,promoted,promoted*100./events);
        ok(Math.abs(events*1./shown-.20)<.009&&Math.abs(promoted*1./events-.50)<.016,"distribution");
    }
    static Machine forced(int type,Economy.Account wallet){
        for(int k=1;k<500;k++){int seed=272177*k;
            Machine m=wallet.machine(1,seed);m.board=new Playfield(seed);m.balance=wallet.credit;
            boolean promoted=type>=2;
            var t=new Machine.Ticket(true,false,6,0,3,0,5,false,type!=0,promoted,false,-1,21);
            m.run=t;m.plan();
            if(!m.battle||m.big!=(type%2!=0))continue;
            m=wallet.machine(1,seed);m.board=new Playfield(seed);m.balance=wallet.credit;
            ok(m.ledger.reserve(),"reserve");m.stock.add(t);m.start();return m;
        }
        throw new AssertionError("unreachable");
    }
    static void play(int type,int speed,boolean push,boolean close){
        var w=new Economy.Account(50);var m=forced(type,w);m.speed=speed;
        var remote=new Machine(1);remote.mount();List<Integer> voice=new ArrayList<>();
        m.fx=i->{if(i>=49&&i<63)voice.add(i);};
        boolean seen=false,four=false;int entered=0;
        var d=new Dashboard();
        for(int k=0;k<7500&&m.busy();k++){
            if(m.phase==CHANCE&&!seen){
                seen=true;ok(m.target==30&&m.paidCount==30&&m.balls==450&&m.refund==6,"spoiler or paid wrong");
                int[] packet=RelayState.capture(m,true,new int[]{63});ok(RelayState.valid(packet),"wire");
                RelayState.apply(packet,remote);
                ok(remote.pushable()&&remote.big==m.big&&remote.enemy==m.enemy&&!remote.earlySeven(),"mirror");
                if(close){m.ledger.close();m.ledger.close();ok(w.credit==49+(type>=2?20:6),"close battle");return;}
                if(push){
                    d.cabinet.zoom=(speed==1);
                    d.down(m,640,speed==1?486:400);
                    ok(m.phase==IMPACT&&!m.auto,"clicked");
                }
            }
            if(m.phase==ROUND&&m.paidCount==30&&!four){
                four=true;ok(m.target==100&&m.chapter()==3&&m.balls==450&&m.refund==20,"resume");
            }
            if(m.phase==ENTER)entered++;
            m.update(50);
            ok(m.balls==15*m.board.prizes&&m.board.entries==0,"wrong lane");
        }
        ok(!m.busy()&&seen&&four==(type>=2)&&m.left==(type==0?0:12)&&(entered>0)==(type!=0),"exit");
        ok(m.balls==(type>=2?1500:450)&&m.spins==1&&m.wins==1,"pay");
        if(speed==0){
            ok(voice.get(0)==59+type%2&&voice.get(1)==62,"intro voice");
            if(type>=2)ok(voice.contains(61)&&Collections.frequency(voice,62)==2,"upgrade voice");
        }
        m.ledger.close();ok(w.credit==49+(type>=2?20:6),"tokens");
    }
    public static void main(String[] args){
        sample();
        for(int type=0;type<4;type++){
            play(type,0,false,true);
            for(int sp=0;sp<3;sp++)for(boolean p:new boolean[]{true,false})play(type,sp,p,false);
        }
        System.out.println("24 physical end-to-end routes, 4 early closes, both 3R tiers, manual+timeout, audio order, 4R restart, terminal payout OK");
    }
}
