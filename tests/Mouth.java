package vein;
public class Mouth{
    static boolean ball(int x,int y,int vx,int vy,boolean open) {
        Playfield b=new Playfield();var a=new Playfield.Ball(0,false);a.age=1;a.x=x;a.y=y;a.vx=vx;a.vy=vy;b.live.add(a);
        if(open){b.wings=1;b.timer=5;}
        b.step(6,false,null);
        if(!b.live.isEmpty())throw new AssertionError("stuck");
        return b.entries==1;
    }
    public static void main(String[] args){
        if(!ball(640,709,0,80,false))throw new AssertionError("closed gap");
        int slow=0,fast=0,pass=0;
        for(int x=575;x<640;x++){
            if(!ball(x,747,35,35,true))slow++;
            if(!ball(x,747,655,200,true))fast++;
            if(ball(x,747,195,165,true))pass++;
        }
        System.out.printf("Open wing, 65 approaches per set. Slow misses %d, fast misses %d, moderate entries %d. Closed central drop OK.%n",slow,fast,pass);
        if(slow==0||fast==0||pass==0)throw new AssertionError("wing dependency");
        int n=0,closed=0,open=0,hits=0,timeout=0;
        for(int power:new int[]{5,30,55,75,100}){
            var b=new Playfield(9413+power);b.power=power;
            while(b.shots<1000)b.step(.2,true,null);
            b.step(22,false,null);
            n+=b.shots;closed+=b.shutEntries;open+=b.openEntries;hits+=b.entries;timeout+=b.timeout;
            if(b.shots!=b.outs+b.entries)throw new AssertionError("leak");
        }
        System.out.printf("n=%d hits=%d closed=%d open=%d moving=%d timeout=%d%n",n,hits,closed,open,hits-closed-open,timeout);
        if(closed<20||open<20||timeout>0)throw new AssertionError("coverage");
    }
}
