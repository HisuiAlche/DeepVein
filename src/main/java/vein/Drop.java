package vein;
import static java.lang.Math.*;
import static vein.Machine.Phase.*;

final class Drop {
    static final int REVEAL=910, RISE=480;
    static int impact(Machine.Phase phase){return phase==STRIKE?285:390;}
    static double travel(Machine.Phase phase,int age){
        if(phase==WIN)return retract(age);
        if(phase!=BRANCH&&phase!=STRIKE)return 0;
        double t=age-impact(phase);
        if(t<0)return pow((double)age/impact(phase),2.1);
        if(t<350)return 1-.13*abs(sin(t*.026))*exp(-t/145.);
        if(phase==STRIKE)return 1;
        return retract(t-450);
    }
    static double retract(double age){
        double p=min(1,max(0,age/RISE));
        return 1-p*p*(3-2*p);
    }
}
