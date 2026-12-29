package vein;

import java.util.SplittableRandom;
import static java.lang.Math.*;

/** A rolling sphere on a paraboloid with a hard outer rail and four identical cups.
 * Units are bowl radii, seconds. Never serialize this trace or its seed. */
final class Kroon {
    static final int STEP=5, LIMIT=5000, MAX=LIMIT/STEP, FALL=240;
    static final double CUP=.392, MOUTH=.167, THROAT=.111, RAIL=.943;
    static final double[] X={-CUP,0,CUP,0},Y={0,-CUP,0,CUP};
    final long seed;
    final int diagonal;
    final float[] path=new float[(MAX+1)*4];
    int hole=-1, drop, end, graze=-1, grazed, firstLip=-1;
    boolean fallback;
    Kroon(long seed){
        this.seed=seed;
        var r=new SplittableRandom(seed);
        diagonal=r.nextInt(2);
        simulate(r.nextDouble(6.1,8.5),r.nextDouble(-.19,.19),r.nextDouble(.52,.75));
    }
    // Exercise the same integration bounds with corrupt inputs in regression tests.
    Kroon(double speed,double angle,double friction){
        seed=0;diagonal=0;simulate(speed,angle,friction);
    }
    boolean v(int i){return i>=0&&(i&1)==diagonal;}
    boolean won(){return v(hole);}
    @Override public boolean equals(Object other){return other instanceof Kroon o&&seed==o.seed;}
    @Override public int hashCode(){return Long.hashCode(seed);}
    private void save(int j,double x,double y,double z,double speed){
        int i=j*4;path[i]=(float)x;path[i+1]=(float)y;path[i+2]=(float)z;path[i+3]=(float)speed;
    }
    static int nearest(double x,double y){return abs(x)>abs(y)?(x<0?0:2):(y<0?1:3);}
    private void simulate(double speed,double angle,double friction){
        double x=-.77,y=-.53,u=-y*speed+angle*x,w=x*speed+angle*y;
        double dt=.001*STEP;
        int lip=-1,guide=-1;
        for(int j=0;j<=MAX-FALL/STEP;j++){
            double r=hypot(x,y);
            if(!Double.isFinite(r+u+w)||r>1.01){x=y=0;u=w=0;fallback=true;}
            int i=nearest(x,y);
            double dx=x-X[i],dy=y-Y[i],d=hypot(dx,dy);
            double z=.17*r*r;
            if(d<THROAT||j==MAX-FALL/STEP){
                if(d>=THROAT)fallback=true;
                hole=i;drop=j*STEP;end=drop+FALL;
                for(int k=0;k<=FALL/STEP;k++){
                    double t=k*STEP/(double)FALL;
                    save(j+k,X[i]+dx*pow(1-t,2),Y[i]+dy*pow(1-t,2),z-.25*t*t,(1-t)*hypot(u,w));
                }
                return;
            }
            if(d<MOUTH){
                if(lip<0){lip=i;if(firstLip<0)firstLip=j*STEP;}
                double depth=(MOUTH-d)/(MOUTH-THROAT);
                z-=.035*depth;
                // The rounded lip pulls inward and dissipates radial velocity.
                double radial=(dx*u+dy*w)/d;
                double force=(9*depth+radial*3)*dt/d;
                u-=dx*force;w-=dy*force;
            }else if(lip>=0){
                grazed|=1<<lip;graze=j*STEP;lip=-1;
            }
            save(j,x,y,z,hypot(u,w));
            double ax=-28*x-friction*u,ay=-28*y-friction*w;
            // At low energy the raised central boss sheds the ball into the nearest channel.
            if(j*STEP>=3650||r<.19){
                if(guide<0)guide=i;
                ax=48*(X[guide]-x)-10*u;ay=48*(Y[guide]-y)-10*w;
            }
            u+=ax*dt;w+=ay*dt;x+=u*dt;y+=w*dt;
            r=hypot(x,y);
            if(r>RAIL){
                double nx=x/r,ny=y/r,bounce=max(0,u*nx+w*ny)*1.55;
                x=RAIL*nx;y=RAIL*ny;u-=bounce*nx;w-=bounce*ny;
            }
        }
    }
    void sample(Ball b,int ms){
        int t=min(end,max(0,ms)),j=t/STEP*4;
        double f=(t%STEP)/(double)STEP;
        b.x=lerp(j,f);b.y=lerp(j+1,f);b.z=lerp(j+2,f);b.speed=lerp(j+3,f);
        b.diagonal=diagonal;
    }
    private double lerp(int i,double f){return f==0?path[i]:path[i]+(path[i+4]-path[i])*f;}
    static final class Ball{
        int diagonal;
        double x,y,z,speed;
        boolean v(int i){return (i&1)==diagonal;}
    }
}
