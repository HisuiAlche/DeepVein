package vein;
import java.util.*;
import static vein.Custom.*;
import static vein.Machine.Phase.*;
import static vein.Verify.check;

/** Same random inputs per setting. Each trial starts an accepted entry immediately.
 * Count actual public cues and visible graphics on the path to the decision. */
public class CustomRates {
    static final int N=100000;
    static final String[] LABEL={"warning","color","lamp","whisper","premium","preview"};
    static void measure(int mask,boolean st){
        Machine m=new Machine(st?14027:14028);m.setting=3;m.custom.flags=mask;
        int hits=0;
        int[] count=new int[6],win=new int[6],sounds=new int[2];
        m.fx=x->{if(x==Sfx.VEIN)sounds[0]++;if(x==Mina.FIRST+51)sounds[1]++;};
        for(int j=0;j<N;j++){
            // Sample a mid-ST spin, independent of the number of previous wins.
            m.left=st?6:0;m.chain=st?2:0;m.stage=st?6:0;
            sounds[0]=sounds[1]=0;
            m.fire();var t=m.run;
            check(t.rush()==st,"mode");
            if(t.hit())hits++;
            boolean[] seen=new boolean[6];seen[1]=m.custom.color(t)>0;
            while(m.busy()){
                seen[2]|=m.custom.lit;
                seen[3]|=m.custom.whisper;
                seen[4]|=m.custom.prism||m.mina.reveal!=0||m.mina.line==53;
                seen[5]|=m.phase==PRE&&!m.custom.quiet;
                if(m.phase==STRIKE||m.phase==SETTLE||m.phase==REVIVE)break;
                Verify.step(m);
            }
            seen[0]=sounds[0]!=0;
            if(seen[3])check(sounds[1]==1,"whisper");
            check(sounds[0]<=1,"one warning");
            if((mask&READ)!=0&&seen[1])check(!seen[0]&&!seen[2]&&!seen[3]&&!seen[4],"color stack");
            check((seen[0]?1:0)+(seen[2]?1:0)+(seen[3]?1:0)+(seen[4]?1:0)<=1,"stack");
            for(int i=0;i<6;i++)if(seen[i]){
                count[i]++;if(t.hit())win[i]++;
            }
            m.phase=IDLE;m.film.clear();m.mina.advance(20000);
        }
        for(int i=0;i<6;i++)if(mask==0||mask==ALL||mask==(1<<i)){
            if(i==1&&(mask&READ)!=0)check(win[i]*100>count[i]*35,"combined color reliability");
            if(i>=2&&i<=4)check(count[i]==win[i],"false confirmation");
            System.out.printf(Locale.ROOT,"%s,%d,%s,%d,%d,%d,%d,%.3f,%.3f,%.3f%n",
                st?"ST":"normal",mask,LABEL[i],N,hits,count[i],win[i],count[i]*100./N,
                win[i]*100./Math.max(count[i],1),win[i]*100./hits);
        }
    }
    public static void main(String[] args){
        System.out.println("mode,mask,effect,spins,hits,occurrences,positive,frequency_pct,reliability_pct,coverage_pct");
        for(boolean st:new boolean[]{false,true})
            for(int mask:new int[]{0,WARN,READ,LAMP,MINA,RARE,SIMPLE,ALL})measure(mask,st);
    }
}
