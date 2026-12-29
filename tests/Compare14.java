package vein;
import java.util.*;
import static vein.Machine.Phase.*;
/** All customizations enabled. */
public class Compare14 {
    public static void main(String[] args){
        for(int setting=1;setting<=6;setting++){
            Machine m=new Machine(20261227L+setting);
            m.setting=setting;m.custom.flags=Custom.ALL;
            long sequence=1;
            int st=0,sh=0,nh=0,rush=0,ten=0,duels=0,up=0;
            for(int i=0;i<500000;i++){
                m.fire();var t=m.run;int before=m.balls;
                if(t.rush()){st++;if(t.hit())sh++;}
                else if(t.hit()){nh++;if(t.rushIn())rush++;}
                while(m.busy()){
                    if(m.phase==DUEL)duels++;
                    if(m.phase==PROMOTE)up++;
                    if((m.phase==PUSH||m.phase==CHANCE)&&(i%2==0))m.fire();
                    if(m.collecting()){while(m.collecting())m.award();}
                    else m.tick(m.span-m.age);
                }
                if(!t.rush()&&m.balls-before==1500)ten++;
                sequence=31*sequence+t.hashCode();
                sequence=31*sequence+Arrays.hashCode(m.digits);
                sequence=31*sequence+m.left;
                sequence=31*sequence+m.balls;
            }
            System.out.printf("%d %d %d %d %d %d %d %d %d %d %d %016x%n",setting,500000-st,nh,rush,nh-ten,ten,duels,up,st,sh,m.balls,sequence);
        }
    }
}
