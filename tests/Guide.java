package vein;
import java.io.*;
import javax.imageio.ImageIO;
import java.util.*;
public final class Guide {
    static void check(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        Machine m=new Machine(89);m.mount();m.practice(100);
        List<Integer> notes=new ArrayList<>();m.fx=notes::add;
        Dashboard d=new Dashboard();d.key(m,'S');d.key(m,'1');check(m.setting==1);
        d.down(m,707,657);check(m.setting==6);
        d.down(m,924,660);check(notes.equals(List.of(49)));
        for(int i=1;i<=56;i++)d.key(m,'P');
        for(int i=0;i<=56;i++)check(notes.get(i)==49+i%56);
        check(m.balance==100&&m.spins==0&&m.ledger.due()==0);
        new File("qa").mkdirs();
        ImageIO.write(d.render(m),"png",new File("qa/guide9.png"));
        d.key(m,27);m.trigger();d.key(m,'S');d.key(m,'3');check(m.setting==6);
        d.key(m,27);m.board.live.clear();m.queue();d.key(m,'S');d.key(m,'3');check(m.setting==6);
        Machine c=new Machine(74);c.mount();c.remote=i->{throw new AssertionError();};
        c.command('S');c.command('6');c.command('P');check(c.setting==3&&c.menu==0);
        for(int stage=0;stage<7;stage++)for(int rounds:new int[]{3,10}){
            Machine a=new Machine(22);a.stage=stage;a.target=rounds*10;
            notes.clear();a.fx=notes::add;
            for(int n=0;n<rounds;n++){
                a.paidCount=n*10;a.guide();
                check(notes.get(n)==49+a.page()&&a.page()>=0&&a.page()<=9);
            }
            check(notes.get(0)==49&&notes.get(rounds-1)==58&&notes.get(1)==50+stage);
            check(new HashSet<>(notes).size()==rounds);
        }
        System.out.println("Free-play settings, voice monitor, all 3R and 10R sequences, active and remote locks OK");
    }
}
