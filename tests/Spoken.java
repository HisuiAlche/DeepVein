package vein;
import static vein.Machine.Phase.*;
import java.util.*;
/** Count actual audio emissions (not merely planned lines), at variable frame intervals. */
class Spoken{
    static void check(boolean value,String msg){if(!value)throw new AssertionError(msg);}
    public static void main(String[] args){
        int[] counts=new int[Mina.COUNT],rank=new int[8],stWin=new int[4],stMiss=new int[4];
        int[] last={-1},calls={0},strength={0};int total=0;
        for(int setting=1;setting<=6;setting++){
            var m=new Machine(8200+setting);m.setting=setting;
            last[0]=-1;
            m.fx=id->{
                if(!Sfx.speech(id))return;
                int n=id-Mina.FIRST;counts[n]++;
                if(n>=14&&n<18){
                    check(m.phase==SPIN&&m.repeat==m.run.repeats()&&n!=last[0],"tenpai");
                    calls[0]++;last[0]=n;
                }
                if(n>=18&&n<24){strength[0]=n<21?1:2;check(m.run.route()>=4,"weak");}
                if(n>=42&&n<=45){
                    if(n==Mina.FINAL_CALL)check(m.span>=Mina.MS[n]+Mina.BREATH_MS,"long call truncated");
                    else check(Mina.MS[n]<=1450,"short ST timing");
                    check(m.run.rush()&&m.left==(n<44?3:1),"ST countdown");
                    (m.run.hit()?stWin:stMiss)[n-42]++;
                }
                if(n>=50)check(m.run.hit(),"premium");
            };
            for(int i=0;i<100000;i++){
                calls[0]=strength[0]=0;m.fire();var t=m.run;
                int secret=m.mina.secret;
                while(m.busy()){
                    if(m.collecting()){while(m.collecting())m.award();}
                    else m.tick(Math.min(m.span-m.age,i<3000?17+i%37:10000));
                }
                boolean silent=secret==Mina.ECHO||secret==Mina.SILENT;
                check(calls[0]==((silent||t.route()==-2)?0:1),"missing reach");
                check(strength[0]==m.mina.rank,"dropped rank");
                if(t.rush()||t.route()==-2)continue;
                int g=(secret==0?strength[0]:3)*2;rank[g]++;if(t.hit())rank[g+1]++;
                total++;
            }
        }
        System.out.println("Normal tenpai "+total+" "+Arrays.toString(rank));
        System.out.println("Voice counts "+Arrays.toString(counts));
        for(int i=14;i<56;i++)check(counts[i]>0,"unused voice "+i);
        System.out.println("ST hits "+Arrays.toString(stWin)+" misses "+Arrays.toString(stMiss));
        for(int i=0;i<4;i++)check(stWin[i]>0&&stMiss[i]>0,"one-sided ST cue");
        check(rank[6]==rank[7],"miss");
        for(int i=2;i<8;i+=2)check((long)rank[i+1]*rank[i-2]>(long)rank[i-1]*rank[i],"order");
    }
}
