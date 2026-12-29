package vein;
import static vein.Machine.Phase.*;
import static vein.Verify.check;
import javax.imageio.ImageIO;
import java.io.*;
public class Pacing {
    static Machine finalSpin(int cue,int route,boolean hit,int index,int speed){
        var a=new Machine(29);a.mount();a.stage=6;a.left=1;a.chain=6;a.speed=speed;
        a.mina.last[44]=index==44?45:44;
        a.run=new Machine.Ticket(hit,true,route,cue,2,0,5,false,true,false,false,-1,8);
        a.compose();
        return a;
    }
    static void timing(){
        for(int[] p:new int[][]{{0,-2,0},{1,-2,0},{3,14,1},{3,14,0}}){
            for(int i:new int[]{44,45})for(int dt:new int[]{17,40,50}){
                Machine a=finalSpin(p[0],p[1],p[2]>0,i,0);
                var phase=a.phase;int span=a.span;
                check(a.mina.line==i,"take");check(span==(i==44?2480:p[0]==0?870:850),"timing");
                if(i==44){
                    check(RelayState.valid(RelayState.capture(a,true,new int[0])),"voice sync");
                    int elapsed=0;
                    while(elapsed+dt<Mina.MS[i]){a.tick(dt);elapsed+=dt;check(a.phase==phase&&a.mina.line==44,"cut");}
                    a.tick(span-1-elapsed);
                    check(a.phase==phase&&a.mina.remain==0,"breath");
                    a.tick(1);check(a.phase!=phase,"stuck");
                }
            }
            check(finalSpin(p[0],p[1],p[2]>0,44,1).span==(p[0]==0?870:850),"fast");
        }
        var a=finalSpin(3,14,true,44,0);Seven.until(a,WIN);
        check(a.span==5000&&a.chain==7,"gate");a.tick(4999);
        check(RelayState.valid(RelayState.capture(a,true,new int[0]))&&a.phase==WIN,"late gate");
        a.tick(1);check(a.phase==ANNOUNCE&&a.bonusPaid==0,"announce");a.tick(a.span);
        check(a.phase==AIM&&a.bonusPaid==0,"auto");Seven.until(a,IDLE);
        check(a.balls==1500&&a.left==12,"payout");
        a=finalSpin(3,14,true,44,0);a.chain=5;Seven.until(a,WIN);check(a.span==2540,"other win");
        System.out.println("ST 44/45, no cue, reach, miss/hit, 17/40/50 ms, speed, 5 s gate, relay, payout OK");
    }
    static void gallery()throws Exception{
        new File("qa").mkdirs();
        var m=new Machine(1);m.mount();m.practice(100);var d=new Dashboard();var lcd=d.cabinet.lcd;
        d.key(m,'G');
        ImageIO.write(lcd.render(m),"png",new File("qa/collection.png"));
        d.down(m,64+201,180+604);d.up(m,64+201,180+604);
        check(m.menu==3&&m.album.festival&&m.album.song,"click preview");
        Sfx.broken=true;Sfx.sync(m);check(Sfx.track==3,"track");
        m.update(2000);
        ImageIO.write(lcd.render(m),"png",new File("qa/festival.png"));
        lcd.click(m,960,685);Sfx.sync(m);check(!m.album.song&&Sfx.track==-1,"stop");
        d.key(m,'B');check(m.album.song,"play");
        d.key(m,27);check(!m.album.song&&!m.album.festival&&m.menu==3,"return");
        d.key(m,'F');check(m.album.festival&&m.album.song,"G F");
        lcd.click(m,300,420);d.key(m,'D');d.key(m,'F');check(m.album.song&&m.album.festival,"D F");
        d.key(m,27);d.key(m,27);
        check(m.menu==0&&m.journal.unlocked==0&&m.balance==100&&m.spins==0,"no unlock");
        d.key(m,'G');d.key(m,'Y');check(m.view.mina.line==44,"preview long take");
        System.out.println("Festival click, track 3, sound toggle, exit, G F, D F, trial isolation and G Y OK");
    }
    public static void main(String[] args)throws Exception{timing();gallery();}
}
