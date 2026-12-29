package vein;

import static vein.Machine.Phase.*;
import java.util.*;

public class Verify {
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    // Fast ledger test supplies a sequence of validated entries. Flow also exercises
    // complete rounds with the physics simulation and no injected credits.
    static void step(Machine m){
        if(m.collecting()){while(m.collecting())m.award();}
        else m.tick(m.span-m.age);
    }
    static void exercise(boolean button){
        Machine m=new Machine(5287);
        int spins=0,st=0,hits=0,stHits=0,pay=0,exit=0,rev=0,entry=0,push=0;
        int[] routes=new int[15];
        for(int i=0;i<100000;i++){
            check(!m.busy(),"stalled");boolean high=m.high();int previous=m.left;
            m.fire();Machine.Ticket t=m.run;spins++;if(high)st++;
            if(t.hit()){hits++;if(high)stHits++;pay+=t.upgrade()||t.rush()||t.digit()==7?1500:450;}
            if(t.route()>=0)routes[t.route()]++;
            if(t.color()==5||t.cue()==6||t.route()==11)check(t.hit(),"premium miss");
            int limit=50;
            while(m.busy()&&limit-->0){
                if(m.phase==PUSH){push++;if(button)m.fire();}
                if(m.phase==REVIVE)rev++;
                if(m.phase==EXIT)exit++;
                if(m.phase==ENTER)entry++;
                step(m);
            }
            check(limit>0&&m.wins==hits&&m.balls==pay,"end ledger");
            check(m.left==(t.hit()&&t.rushIn()?12:Math.max(0,previous-1)),"ST");
            check((m.digits[0]==m.digits[1]&&m.digits[1]==m.digits[2])==t.hit(),"reels");
            check(m.stage>=0&&m.stage<=6&&(m.stage==6)==m.high(),"stage");
        }
        for(int n:routes)check(n>0,"unreachable route");
        check(exit>0&&rev>0&&entry>0,"special routes");
        System.out.printf("push=%s, normal %d/%d, ST %d/%d, exits %d, revivals %d, prompt %d, payout %d%n",button,hits-stHits,spins-st,stHits,st,exit,rev,push,pay);
    }
    static void queue(){
        Machine m=new Machine(677889);
        Deque<Machine.Ticket> low=new ArrayDeque<>(),high=new ArrayDeque<>();
        for(int i=0;i<30000;i++){
            if(!m.busy()){
                m.queue();(m.high()?high:low).add(m.stock.peekLast());m.start();
            }
            var t=m.run;
            check(t==(t.rush()?high:low).removeFirst(),"FIFO failed");
            check(t.rush()==m.high(),"mode conflict");
            int before=m.spins;
            for(int j=0;j<40&&m.busy()&&m.spins==before;j++){
                while(m.stock.size()<m.capacity()){
                    m.queue();(m.high()?high:low).add(m.stock.peekLast());
                }
                check(m.stock.size()<=4,"overfull");step(m);
            }
            check(!m.busy()||m.spins==before+1,"bad boundary");
        }
        System.out.println("30,000 spins with filled queues, both ticket orders intact");
    }
    static void gallery(){
        Machine m=new Machine(241);Show s=new Show();m.fire();m.fire();int phaseAge=m.age;
        Machine.Ticket t=m.run;int count=m.stock.size();var phase=m.phase;
        for(int i=0;i<21;i++){
            m.command('D');s.click(m,134+322*(i%3),169+60*(i/3));
            check(m.view!=null,"gallery click");int n=0;
            while(m.view!=null&&n++<160){
                Machine a=m.view;if(a.phase==PUSH)m.command(32);
                if(!a.collecting())s.render(m);m.update(a.span-a.age);
            }
            check(n<160&&m.stock.size()==count&&m.run==t&&m.age==phaseAge&&m.phase==phase,"demo mutated game");
        }
        Machine k=new Machine(241);k.fire();k.fire();
        check(m.draw().equals(k.draw()),"demo affects RNG");
        m.command('D');m.command(10);m.command(27);check(m.view==null,"cancel");
        Machine v=new Machine(90124);
        for(int i=1;i<=6;i++){
            v.command('S');v.choose(i%6);v.update(1500);check(v.stage==i%6&&!v.busy(),"manual transition");
        }
        v.command('A');v.command('X');v.command('X');
        for(int i=0;i<10000;i++){v.update(50);check(v.spins>0&&v.stock.size()<=4,"autoplay");}
        System.out.println("21 demos rendered through all phases, 6 manual transitions, 4x autoplay OK. JP supported: "+(s.font.canDisplayUpTo("鉱脈覚醒")==-1));
    }
    public static void main(String[] args){exercise(false);exercise(true);queue();gallery();}
}
