package vein;
import static vein.Verify.check;
import static vein.Machine.Phase.*;
import java.util.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
class CounterGap {
    static Hall old(Hall h){int[] a=h.snapshot();a[15]=0;return Hall.decode(a,true,true);}
    public static void main(String[] args)throws Exception{
        long[] date={20001};
        var h=new Hall();h.days=new BusinessDays(()->date[0]);
        for(int i=0;i<99;i++)h.begin(false,75);
        check(h.todayGap()==99&&old(h).gap()==99,"no hits");
        h.hit(false,1);h.credit(450);
        check(h.todayGap()==0&&h.spins==99&&h.wins==1&&h.net==450-99*75,"hit");
        for(int i=0;i<12;i++)h.begin(true,75);
        check(h.todayGap()==12&&old(h).gap()==12,"ST and old history");
        h.hit(true,2);h.credit(1500);h.hit(true,2);
        check(h.todayGap()==0&&h.wins==2&&h.spins==111,"rush win");
        for(int i=0;i<135;i++)h.begin(false,75);
        var saved=h.days.window[0];
        check(Hall.decode(saved.snapshot(),true,true).gap()==135,"full persistence");
        var truncated=old(saved);check(truncated.gap()==-72,"truncated");
        truncated.begin(false,75);check(Hall.decode(truncated.snapshot(),true,true).gap()==-73,"persist lower bound");
        truncated.hit(false,1);check(truncated.gap()==0,"first hit restores precision");
        h.days.window[0]=old(saved);
        var m=new Machine(7);m.mount();m.hall=h;m.multi=m.exactOnly=m.noRoom=true;
        m.spins=3;m.balls=450;m.stake=64;
        var a=Packed.decode(Packed.encode(RelayState.capture(m,true,new int[6])));
        var copy=new Machine(2);copy.mount();RelayState.apply(a,copy);
        check(RelayState.valid(a)&&copy.currentGap()==-72&&copy.multi&&copy.noRoom&&copy.exactOnly&&copy.spins==3&&copy.difference()==225,"relay");
        h.days.window[0]=saved;
        date[0]++;h.days.advance();check(h.todayGap()==0&&h.days.window[1].gap()==135,"roll");
        h.hit(false,1);check(h.todayGap()==0&&h.days.window[1].gap()==0,"crossing");
        h.begin(false,75);h.days.reset();check(h.todayGap()==0&&h.spins==247,"daily only");
        var game=new Machine(739);game.mount();game.practice(20000);int gap=0,wins=0,st=0;
        for(int i=0;i<2000;i++){
            game.fire();gap++;check(game.currentGap()==gap,"start");
            boolean hit=false;
            while(game.busy()){
                Verify.step(game);
                if(game.phase==WIN){hit=true;gap=0;wins++;if(game.run.rush())st++;}
                check(game.currentGap()==gap,"reset on reveal only");
            }
            check(hit==game.run.hit()&&game.spins==i+1&&game.hall.net==game.difference(),"ledger");
        }
        check(wins>0&&st>0,"both hit types");
        var early=new Machine(823);early.practice(10000);
        do{early.fire();if(early.run.hit())break;while(early.busy())Verify.step(early);}while(true);
        early.hall.close(early);check(early.currentGap()==0&&early.hall.wins==1,"early settle");
        var m2=new Machine(127);m2.mount();m2.hall=MeterView.sample();m2.remote=k->{};
        m2.multi=true;m2.stake=1;m2.balance=m2.total=125;
        var ui=new Dashboard();ui.token="試験コイン";
        check(m2.currentGap()==48,"sample");
        ImageIO.write(ui.render(m2),"png",Path.of("qa/gap.png").toFile());
        System.out.println("CounterGap: 2000 draws, "+wins+" hits incl. "+st+" ST, first reveal, early close, rollover, legacy and sync OK");
    }
}
