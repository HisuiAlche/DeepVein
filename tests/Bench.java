package vein;

import java.util.*;
import static vein.Machine.Phase.*;

public final class Bench {
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    static void geometry(){
        for(int w:new int[]{320,427,640,853,1280,1920,3440})for(int h:new int[]{240,270,360,480,720,1080,1440}){
            Fit f=Fit.screen(w,h);check(f.y()+f.h()<=h&&f.x()>=0&&f.x()+f.w()<=w,"screen");
            check(f.localX(f.x()+f.w()*.5)==840&&f.localY(f.y()+f.h()*.5)==540,"mouse transform");
        }
        check(RelayState.volume(14)==0&&RelayState.volume(18)==0&&RelayState.volume(1)<.21&&RelayState.volume(1)>RelayState.volume(7),"attenuation");
        System.out.println("49 scaled viewports and attenuation curve OK");
    }
    static void shots(){
        int total=0,entries=0;
        for(int power:new int[]{5,30,55,75,100}){
            Playfield a=new Playfield(),b=new Playfield();a.power=b.power=power;
            for(int j=0;j<2400;j++){
                a.step(.10,true,null);b.step(.025,true,null);b.step(.075,true,null);
                check(a.shots==a.live.size()+a.outs+a.entries,"lost ball");
            }
            a.step(14,false,null);b.step(14,false,null);
            check(a.live.isEmpty()&&a.entries>8&&a.outs>a.entries,"drain and gate");
            check(a.shots==b.shots&&a.entries==b.entries,"frame rate");
            total+=a.shots;entries+=a.entries;
        }
        System.out.printf("Shots %d, start %d, out %d. No leftover balls.%n",total,entries,total-entries);
    }
    static void controls(){
        Machine m=new Machine(641);m.board=new Playfield();
        Cabinet c=new Cabinet();c.click(m,1104,853);
        check(m.spins==0&&m.board.shots==1,"launch must not draw");
        // A fixed-length burst can miss the narrower central path. Test the
        // toggle separately, then wait for an actual physical entry.
        for(int i=0;i<400;i++)m.update(40);
        check(m.auto&&m.board.shots>10,"toggle stays on");
        for(int i=0;i<1200&&m.spins==0;i++)m.update(40);
        m.command('A');int n=m.board.shots;
        check(m.spins>0&&n>10&&m.board.entries>=m.spins,"toggle launch");
        m.update(700);check(n==m.board.shots,"release");
        c.key(m,39);check(m.board.power==60,"adjust");
        c.key(m,'F');check(c.zoom,"zoom");c.key(m,'F');
        c.click(m,160,1000);check(m.menu==1,"gallery");
        c.click(m,300,788);check(m.view!=null,"rainbow");
        Machine mirror=new Machine(9);mirror.mount();Cabinet watch=new Cabinet();
        int drops=0;var ids=new ArrayList<Integer>();m.view.fx=ids::add;
        boolean win=false;
        for(int k=0;k<2700&&m.view!=null;k++){
            Machine v=m.active();
            int[] a=RelayState.capture(m,true,new int[]{1,44});
            check(RelayState.valid(a),"relay validity "+v.phase);
            RelayState.apply(a,mirror);
            check(v.age==mirror.age&&v.phase==mirror.phase&&v.stage==mirror.stage&&m.activeBoard().live.size()==mirror.board.live.size(),"relay roundtrip");
            if(k%95==0)watch.render(mirror);
            if((v.phase==STRIKE||v.phase==BRANCH)&&v.age>=Drop.impact(v.phase)&&v.age<Drop.impact(v.phase)+50){
                check(Drop.travel(v.phase,v.age)>.84,"impact");
                c.render(m);drops++;win|=v.phase==STRIKE;
            }
            m.update(50);
        }
        check(win&&drops==2&&Collections.frequency(ids,44)==2&&m.board.shots==n,"demo isolation or impact");
        int[] idle=RelayState.capture(m,false,new int[]{7,9});
        check(idle[48]==-1&&idle[49]==0&&idle[50]==0,"idle audio");
        idle[25]=99;check(!RelayState.valid(idle),"bad length");
        System.out.println("Toggle on/off, zoom, gallery, 2 motor impacts, spectator render, idle silence and bounds OK");
    }
    public static void main(String[] a){geometry();shots();controls();}
}
