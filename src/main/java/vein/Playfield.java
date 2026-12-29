package vein;

import java.util.*;
import static java.lang.Math.*;

// World coordinates are in cabinet pixels. A launch rail feeds two open pin fields.
// Fixed substeps keep a ball from tunnelling through a nail on a slow frame.
final class Playfield {
    static final double DT=1./240, R=8;
    // Both hinges are the top endpoints of the start pocket side rails.
    static final int CENTER=640, PIVOT=25, HINGE_Y=819, FOOT=859;
    static final int LID_SPAN=51,LID_TOP=767,LID_BOTTOM=788;
    static final int ARM=36, HALF_WIDTH=5, HUB=7;
    static final double CLOSED=toRadians(-10), OPEN=toRadians(52), TRAVEL=.235;
    static int hinge(int side){return CENTER+side*PIVOT;}
    record Pin(int x,int y,int radius){}
    record Edge(int x,int y,int u,int v){}
    static final List<Pin> pins=new ArrayList<>();
    static final List<Edge> rails=new ArrayList<>();
    // Coordinates describe actual collision shapes and are shared with Cabinet.
    static void row(int x,int y,int dx,int dy,int count){
        for(int j=0;j<count;j++)pins.add(new Pin(x+j*dx,y+j*dy,4));
    }
    static {
        for(int side:new int[]{-1,1}){
            for(int[] e:new int[][]{{92,188,92,629},{92,629,378,840},{378,840,505,892},
                    {281,192,281,552},{281,552,321,592},{321,592,640,592},
                    {505,892,594,900}}){
                rails.add(new Edge(side<0?e[0]:1280-e[0],e[1],side<0?e[2]:1280-e[2],e[3]));
            }
            // Three runs of road pins with spill gaps; an upward jump into the central pair.
            int x=640+side*426;
            row(x,674,-side*16,6,6);
            row(x-side*116,714,-side*16,5,7);
            row(x-side*246,751,-side*16,4,6);
            pins.add(new Pin(640+side*75,765,5));
            pins.add(new Pin(640+side*17,742,5));
            rails.add(new Edge(hinge(side),HINGE_Y,hinge(side),FOOT));
            row(640+side*304,616,-side*18,5,5);
            row(640+side*187,645,-side*18,4,4);
            row(640+side*80,674,-side*17,4,3);
        }
        // Left approach: upper fan, two converging banks feeding the spinner,
        // outer spill lane and inner path running down to the first road pins.
        row(101,223,17,8,4);row(272,216,-17,8,4);
        row(143,279,8,16,4);row(230,279,-8,16,4);
        row(125,349,0,18,4);row(248,359,0,18,3);
        row(131,442,11,14,4);row(247,439,-10,15,4);
        row(183,523,16,8,4);row(126,519,8,16,4);
        row(125,603,14,11,5);row(250,581,14,11,4);
        row(180,612,16,8,3);
        // Right route is intentionally less obstructed than the normal route.
        row(1008,232,15,10,4);row(1180,245,-15,10,4);
        row(1046,293,9,15,3);row(1142,298,-9,15,3);
        row(1008,431,10,14,4);rails.add(new Edge(1188,431,1141,500));
        row(1047,595,-14,10,4);row(1156,609,-15,10,5);
        row(1100,591,-16,8,2);
    }

    static final int MOUTH_LEFT=1026,MOUTH_RIGHT=1160;
    static final Pin[][] bands=new Pin[32][];
    static {
        for(int i=0;i<bands.length;i++){
            int y=i*32;
            bands[i]=pins.stream().filter(p->p.y>=y-20&&p.y<y+52).toArray(Pin[]::new);
        }
    }
    static final class Ball {
        double x,y,vx,vy,age,release,power,hit;
        boolean right,passed,bonusShot,crossed;
        Ball(double strength,boolean right){
            power=strength;this.right=right;release=right?.79:.53;
            x=65;y=864;
        }
        void guide(){
            double t=age/release;
            if(t<.54){x=65;y=864-662*t/.54;}
            else{
                double q=(t-.54)/.46;
                if(right){
                    x=65+1029*q;y=202-163*sin(PI*q)-15*q;
                }else{
                    x=65+121*(1-cos(q*PI))*.5;y=202-134*sin(PI*q)-15*q;
                }
            }
            if(age>=release){x=right?1094:186;y=187;vx=power*4;vy=155;}
        }
        double bounce(double cx,double cy,double dist){return bounce(cx,cy,dist,0,0);}
        double bounce(double cx,double cy,double dist,double surfaceX,double surfaceY){
            double a=x-cx,b=y-cy,ds=a*a+b*b;
            if(ds>=dist*dist||ds<1e-10)return 0;
            double d=sqrt(ds);a/=d;b/=d;
            x+=(dist-d)*a;y+=(dist-d)*b;
            double normal=(vx-surfaceX)*a+(vy-surfaceY)*b;
            if(normal>=0)return 0;
            vx-=1.56*normal*a;vy-=1.56*normal*b;
            return -normal;
        }
    }
    static final class Rotor {
        final int x,y=378;
        double angle=.17,omega;
        int touches;
        Rotor(int x){this.x=x;}
        void step(){
            angle=(angle+omega*DT)%(2*PI);omega*=.994;
        }
        double hit(Ball b){
            if(hypot(b.x-x,b.y-y)>56)return 0;
            double impact=b.bounce(x,y,R+12);
            for(int j=0;j<4;j++){
                double a=angle+j*PI/2,dx=cos(a),dy=sin(a);
                double d=min(40,max(10,(b.x-x)*dx+(b.y-y)*dy));
                double nx=b.x-x-d*dx,ny=b.y-y-d*dy,dist=hypot(nx,ny);
                if(dist>=R+5||dist<1e-6)continue;
                nx/=dist;ny/=dist;b.x+=nx*(R+5-dist);b.y+=ny*(R+5-dist);
                double arm=d*(dx*ny-dy*nx),speed=b.vx*nx+b.vy*ny-omega*arm;
                if(speed>=0)continue;
                double impulse=-1.49*speed/(1+arm*arm/1320);
                b.vx+=impulse*nx;b.vy+=impulse*ny;
                omega=min(17,max(-17,omega-impulse*arm/1320));
                impact=max(impact,-speed);touches++;
            }
            return impact;
        }
    }
    final Rotor[] wheels={new Rotor(186),new Rotor(1094)};
    double wings,timer,closeTime,prizeGlow;
    boolean locked,collect;
    int prizes,spills,closedPass,timeout,openEntries,shutEntries;
    boolean open(){return collect&&closeTime<=0;}
    // The network carries normalized travel. The renderer and solver share the same angle.
    double angle(){return CLOSED+(OPEN-CLOSED)*wings*wings*(3-2*wings);}
    double tipX(int side){return hinge(side)+side*ARM*sin(angle());}
    double tipY(){return HINGE_Y-ARM*cos(angle());}
    double wingContact(Ball b,int side,double sx,double uy,double omega){
        double dx=side*sx,dy=uy,rx=b.x-hinge(side),ry=b.y-HINGE_Y;
        double reach=max(0,min(ARM,rx*dx+ry*dy));
        double px=reach*dx,py=reach*dy;
        // Velocity at the contact point, not at the end of the paddle.
        double w=side*omega;
        double hit=b.bounce(hinge(side)+px,HINGE_Y+py,R+HALF_WIDTH,-py*w,px*w);
        return max(hit,b.bounce(hinge(side),HINGE_Y,R+HUB));
    }
    static double segment(Ball b,int x,int y,int u,int v){
        double dx=u-x,dy=v-y;
        double t=min(1,max(0,((b.x-x)*dx+(b.y-y)*dy)/(dx*dx+dy*dy)));
        return b.bounce(x+t*dx,y+t*dy,R+3);
    }
    final ArrayList<Ball> live=new ArrayList<>();
    final Random roll;
    Playfield(){this(682791);}
    Playfield(long seed){roll=new Random(seed);}
    int power=55,shots,entries,outs,overflow;
    double carry,cooldown,gate,tickSound;

    boolean launch(Machine m){
        if(cooldown>0||live.size()>=22||m!=null&&m.sealed()&&!m.collecting())return false;
        boolean right=m!=null&&m.collecting();
        double drive=(right?75:power)-50+roll.nextGaussian()*19;
        Ball shot=new Ball(drive,right||power>=75);shot.bonusShot=right;
        live.add(shot);shots++;cooldown=.60;
        if(m!=null)m.sound(40);return true;
    }
    void step(double seconds,boolean firing,Machine m){
        carry+=seconds;
        while(carry>=DT){
            carry-=DT;gate=max(0,gate-DT);tickSound-=DT;cooldown-=DT;
            locked=m!=null&&m.sealed();collect=m!=null&&m.collecting();
            prizeGlow=max(0,prizeGlow-DT);closeTime=max(0,closeTime-DT);
            timer=max(0,timer-DT);
            double before=angle();
            wings=max(0,min(1,wings+(!locked&&timer>0?1:-1)*DT/TRAVEL));
            double theta=angle(),omega=(theta-before)/DT;
            double sx=sin(theta),uy=-cos(theta);
            for(Rotor wheel:wheels)wheel.step();
            if(firing&&cooldown<=0&&(!locked||collect)&&(m==null||m.auto||m.demo||collect||m.board!=this))launch(m);
            for(int k=live.size()-1;k>=0;k--){
                Ball b=live.get(k);b.age+=DT;
                if(b.age<=b.release+DT){b.guide();continue;}
                b.vy=min(840,b.vy+DT*1210);b.x+=DT*b.vx;b.y+=DT*b.vy;
                if(collect&&b.bonusShot&&!b.crossed&&b.y>=526&&b.vy>0){
                    b.crossed=true;
                    if(open()&&b.x>=MOUTH_LEFT&&b.x<=MOUTH_RIGHT){
                        live.remove(k);prizeGlow=.25;prizes++;m.award();
                        if(m.paidCount%Machine.PER_ROUND==0)closeTime=.23;
                        collect=m.collecting();continue;
                    }
                    m.missed++;if(open())spills++;else closedPass++;
                }
                if(!locked&&!b.bonusShot&&!b.passed&&b.y>574&&b.y<620&&(b.x<280||b.x>1000)){
                    b.passed=true;timer=.61;
                }
                double impact=0;
                for(Rotor wheel:wheels)impact=max(impact,wheel.hit(b));
                if(locked&&b.y>LID_TOP-12&&b.y<LID_BOTTOM+12)
                    impact=max(impact,segment(b,CENTER,LID_TOP,CENTER+(b.x<CENTER?-LID_SPAN:LID_SPAN),LID_BOTTOM));
                for(Edge e:rails){
                    double u=e.u-e.x,v=e.v-e.y;
                    double t=min(1,max(0,((b.x-e.x)*u+(b.y-e.y)*v)/(u*u+v*v)));
                    impact=max(impact,b.bounce(e.x+t*u,e.y+t*v,R+3));
                }
                for(Pin p:bands[max(0,min(31,(int)b.y/32))])if(abs(p.y-b.y)<20)impact=max(impact,b.bounce(p.x,p.y,R+p.radius));
                for(int j=0;j<k;j++){
                    Ball o=live.get(j);
                    if(o.age<=o.release+DT)continue;
                    double dx=b.x-o.x,dy=b.y-o.y,dist=hypot(dx,dy);
                    if(dist>0&&dist<2*R){
                        dx/=dist;dy/=dist;
                        double impulse=min(0,(b.vx-o.vx)*dx+(b.vy-o.vy)*dy)*.8;
                        b.vx-=dx*impulse;b.vy-=dy*impulse;o.vx+=dx*impulse;o.vy+=dy*impulse;
                        b.x+=dx*(2*R-dist);b.y+=dy*(2*R-dist);
                    }
                }
                // Resolve the rigid pocket after the ball pair solver pushes balls apart.
                if(b.y>HINGE_Y-ARM-R-HUB && b.y<HINGE_Y+R+HUB && abs(b.x-CENTER)<PIVOT+ARM+R+HUB){
                    for(int side=-1;side<=1;side+=2)
                        impact=max(impact,wingContact(b,side,sx,uy,omega));
                }
                // A small kick from the spinner breaks near-static balances.
                if(b.age>2&&hypot(b.vx,b.vy)<12&&b.age-b.hit>.18){
                    b.vx+=roll.nextBoolean()?94:-94;b.hit=b.age;
                }
                if(impact>125&&tickSound<=0){
                    tickSound=.083;if(m!=null)m.sound(b.x<640?41:42);
                }
                if(!locked&&!b.bonusShot&&b.vy>0&&b.y>=HINGE_Y&&b.y<HINGE_Y+HUB&&abs(b.x-CENTER)<=PIVOT-R-3){
                    entries++;if(wings<.1)shutEntries++;if(wings>.9)openEntries++;live.remove(k);gate=.36;
                    if(m!=null&&!m.demo){
                        if(m.stock.size()<m.capacity()){
                            m.queue();if(!m.busy())m.start();
                        }else overflow++;
                    }
                }else if(b.y>906||b.age>20||((locked||b.bonusShot)&&b.y>=HINGE_Y&&abs(b.x-CENTER)<PIVOT)){if(b.age>20)timeout++;live.remove(k);outs++;}
            }
        }
    }
}
