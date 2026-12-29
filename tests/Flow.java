package vein;
import static vein.Machine.Phase.*;
import java.util.*;

public class Flow {
    static void ok(boolean b,String what){if(!b)throw new AssertionError(what);}
    static Machine chosen(int route,boolean hit,boolean revive,int digit,boolean upgrade){
        Machine a=new Machine(56);a.board=new Playfield(4621);
        a.run=new Machine.Ticket(hit,false,route,0,3,0,digit,revive,upgrade,upgrade,false,-1,21);
        a.spins=1;a.compose();return a;
    }
    static void round(int digit,boolean upgrade,int speed){
        Machine a=chosen(6,true,false,digit,upgrade);
        List<Integer> events=new ArrayList<>();a.fx=events::add;
        while(a.phase!=PAUSE)a.tick(a.span-a.age);
        ok(a.span==860&&a.music()==-1,"pause");
        a.tick(859);ok(a.phase==PAUSE&&Drop.travel(a.phase,a.age)==0,"motor parked");
        a.tick(1);ok(a.phase==BRANCH,"branch");
        while(a.phase!=PUSH)a.tick(a.span-a.age);
        a.tick(241);a.trigger();ok(a.phase==STRIKE&&a.age==0&&a.wins==0,"instant drop");
        a.tick(285);ok(Drop.travel(STRIKE,a.age)==1&&!events.contains(6),"before reveal");
        a.tick(a.span-a.age);ok(a.phase==WIN&&a.wins==1&&events.get(events.size()-1)==6,"reveal");
        ok(Drop.travel(WIN,0)==1&&Drop.travel(WIN,480)==0,"return timing");
        a.tick(a.span);ok(a.phase==ANNOUNCE,"call");a.tick(a.span);ok(a.phase==AIM,"aim");a.tick(a.span);ok(a.collecting()&&a.balls==0&&a.sealed(),"round not paid yet");
        a.tick(8400);ok(a.balls==0&&a.collecting(),"no time-only credits");
        int orig=a.board.power;int goal=upgrade||digit==7?100:30;
        a.speed=speed;
        int closed=0;boolean wasClosed=false;
        for(int i=0;i<4000&&a.paying();i++){
            a.update(33);
            if(a.board.closeTime>0&&!wasClosed)closed++;
            wasClosed=a.board.closeTime>0;
            ok(a.balls==a.board.prizes*15&&a.board.entries==0&&a.stock.isEmpty(),"round accounting");
            ok(a.board.shots==a.board.live.size()+a.board.outs+a.board.prizes,"lost ball");
            ok(a.board.live.stream().allMatch(q->q.right),"incorrect routing");
        }
        ok(a.phase==BONUS&&a.balls==15*goal&&a.board.power==orig&&closed==goal/10,"target");
        ok(Collections.frequency(events,46)==goal/10,"round bells");
        a.update(500);a.tick(a.span-a.age);
        while(a.busy())a.tick(a.span-a.age);
        ok(a.left==(upgrade?12:0)&&a.balls==goal*15,"post bonus");
        System.out.printf("x%d %dR, %d shots, %d captured, %d paid, %d centre entries%n",Machine.SPEEDS[speed],closed,a.board.shots,a.board.prizes,a.balls,a.board.entries);
    }
    static void branches(){
        for(int route:new int[]{-1,1,6,9})for(int mode=0;mode<3;mode++){
            boolean hit=mode!=0,revive=mode==2&&route>=0;
            Machine a=chosen(route,hit,revive,3,false);
            int strikes=0,miss=0,revivals=0;
            for(int i=0;i<60&&a.busy()&&!a.collecting();i++){
                if(a.phase==MISS)miss++;
                if(a.phase==REVIVE)revivals++;
                if(a.phase==STRIKE)strikes++;
                a.tick(a.span-a.age);
            }
            ok(strikes==(hit?1:0)&&miss==(!hit||revive?1:0)&&revivals==(revive?1:0),"result order");
        }
    }
    static void moving(){
        Playfield b=new Playfield();Machine m=new Machine(7);m.board=b;
        double wa=0;int closures=0;
        for(int k=0;k<1200;k++){
            b.step(.033,true,null);
            if(wa>.5&&b.wings<=.5)closures++;
            wa=b.wings;
        }
        ok(b.wheels[0].touches>0&&closures>0,"windmill and tulip");
        Machine mirror=new Machine(80);mirror.mount();
        var data=RelayState.capture(m,true,new int[]{47});
        ok(RelayState.valid(data),"relay v6");
        RelayState.apply(data,mirror);
        ok(Math.abs(mirror.board.wheels[0].angle-b.wheels[0].angle)<.001,"remote angle");
        System.out.println("Wheel collisions and tulip cycles confirmed. Spectator snapshot OK.");
    }
    public static void main(String[] args){
        for(int i=0;i<3;i++){round(3,false,i);round(7,false,i);round(5,true,i);}
        branches();moving();
    }
}
