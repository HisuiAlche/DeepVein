package vein;
import java.util.*;
public class ReturnRate {
    static void run(int setting,int seed,int trials,int[] results,int index){
        var a=new Economy.Account(trials);
        Machine m=a.machine(1,seed);
        m.setting=setting;
        int normal=0,rush=0;
        for(int i=0;i<trials;i++){
            if(m.high())rush++;else normal++;
            m.fire();
            while(m.busy())Verify.step(m);
        }
        if(m.spins!=trials||m.balls%150!=0)throw new AssertionError();
        m.ledger.close();
        int payout=m.balls/Rules.UNIT;
        if(a.credit!=payout)throw new AssertionError("final balance");
        if(results!=null)results[index]=payout-trials;
        else System.out.printf(Locale.ROOT,"setting=%d spins=%d normal=%d ST=%d payout=%d units ratio=%.3f%% net=%d%n",setting,trials,normal,rush,payout,100.*payout/trials,payout-trials);
    }
    public static void main(String[] args){
        for(int setting=1;setting<=6;setting++){
            run(setting,5287,100000,null,0);
            int[] results=new int[5000];
            int positive=0,even=0;
            for(int i=0;i<results.length;i++){
                run(setting,107374+i*157,100,results,i);
                if(results[i]>0)positive++;
                if(results[i]==0)even++;
            }
            Arrays.sort(results);
            System.out.printf(Locale.ROOT,"100 spins x %d sessions: positive %.2f%%  tied %.2f%%  median %.1f  p10 %d  p90 %d%n",results.length,positive*.02,even*.02,(results[2499]+results[2500])/2.,results[500],results[4500]);
        }
    }
}
