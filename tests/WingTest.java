package vein;
import static vein.Playfield.*;
import static java.lang.Math.*;

public class WingTest {
    static void check(boolean yes,String what){if(!yes)throw new AssertionError(what);}
    static Ball drop(Playfield p,double x,double y,double vx,double vy){
        Ball ball=new Ball(0,false);
        ball.age=1;ball.x=x;ball.y=y;ball.vx=vx;ball.vy=vy;
        p.live.add(ball);return ball;
    }
    static void verifyGeometry(){
        var b=new Playfield();
        for(int side:new int[]{-1,1}){
            check(rails.contains(new Edge(hinge(side),HINGE_Y,hinge(side),FOOT)),"separated hinge");
            for(int frame=0;frame<=1000;frame++){
                b.wings=frame*.001;
                double length=hypot(b.tipX(side)-hinge(side),b.tipY()-HINGE_Y);
                check(abs(length-ARM)<1e-9,"telescoping");
                check(abs(b.tipX(-1)+b.tipX(1)-2*CENTER)<1e-9,"asymmetric");
            }
        }
        b.wings=0;b.timer=.61;
        double old=b.angle();boolean opened=false;
        for(int i=0;i<240;i++){
            b.step(DT,false,null);
            check(opened?b.angle()<=old:b.angle()>=old,"reversal");
            check(abs(b.angle()-old)<.031,"jump");
            old=b.angle();opened|=b.wings==1;
        }
        check(opened&&b.wings==0,"cycle");
    }
    public static void main(String[] args){
        verifyGeometry();
        for(int x=561;x<=719;x+=2){
            Machine m=new Machine(23);m.phase=Machine.Phase.WIN;
            Playfield b=m.board=new Playfield();
            drop(b,x,720,0,300);
            b.step(21,false,m);
            check(b.timeout==0&&b.live.isEmpty()&&b.entries==0,"sealed pocket");
        }
        int in=0,out=0,n=0;
        for(int side:new int[]{-1,1})for(int status=0;status<4;status++)
        for(int vx:new int[]{-220,0,42,180,650})for(int x=1;x<=91;x+=2){
            var p=new Playfield(41);p.wings=status==1||status==3?1:0;p.timer=status==1?5:status==2?.50:0;
            Ball a=drop(p,CENTER+side*x,758,-side*vx,90);
            for(int i=0;i<4500&&!p.live.isEmpty();i++){
                double y=a.y;
                p.step(DT,false,null);
                if(y<HINGE_Y&&a.y>=HINGE_Y){
                    double offset=abs(a.x-CENTER);
                    // The hub is circular; the first substep below its centre
                    // has a smaller horizontal cross-section than the equator.
                    check(hypot(offset-PIVOT,a.y-HINGE_Y)>=HUB+R-1e-6,"hub penetration");
                    if(p.entries==1)check(offset<PIVOT,"outside score");
                    else check(offset>PIVOT,"ball through joint");
                }
            }
            check(p.live.isEmpty()&&p.entries+p.outs==1&&p.timeout==0,"lost or stuck");
            in+=p.entries;out+=p.outs;n++;
        }
        check(in>0&&out>0,"paths");
        System.out.printf("Fixed radius and shared hinges. %d probes, %d in, %d out. No hinge leak.%n",n,in,out);
    }
}
