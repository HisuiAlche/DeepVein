package vein;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static vein.Machine.Phase.*;

// Timed by the game clock. This stream never advances either the draw or promotion RNG.
final class Mina {
    static final int COUNT=69, FIRST=49, END=FIRST+COUNT;
    static final int NORMAL=0,ECHO=1,LAUGH=2,WHISPER=3,CHEER=4,PIKKE=5,SILENT=6;
    static final String[] DEMOS={"いつものリーチ","返事のない坑道","始動の笑い声","耳元のひとこと","先に祝っちゃった！","ピッケの第一声","消えたリーチ","チャンス発展","激アツ発展"};
    static final String[] SUB=new String[COUNT];
    static final int[] MS=new int[COUNT],PRIORITY=new int[COUNT];
    static {
        Arrays.fill(SUB,"…");Arrays.fill(MS,1100);Arrays.fill(PRIORITY,50);
        try(var stream=Mina.class.getResourceAsStream("/vein/lines.tsv")){
            if(stream!=null)try(var r=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){
                r.readLine();
                for(String row;(row=r.readLine())!=null;){
                    String[] c=row.split("\t",-1);
                    int i=Integer.parseInt(c[0]);
                    MS[i]=Integer.parseInt(c[4]);PRIORITY[i]=Integer.parseInt(c[3]);SUB[i]=c[9];
                }
            }
        }catch(IOException|RuntimeException e){System.err.println("DeepVein captions: "+e);}
    }
    final Random random;
    final int[] last=new int[COUNT];
    int secret,reveal,rank,line=-1,remain,shown,forced=-1,forcedRank=-1;
    boolean repeatCall;
    Mina(long seed){random=new Random(seed^0x4d494e41504943L);Arrays.fill(last,-1);}
    void plan(Machine m){
        var t=m.run;
        reveal=secret=rank=0;repeatCall=false;
        if(t.route()==-2)return;
        int r=t.route();
        if(forced>=0)secret=forced;
        else if(t.hit()&&!t.rush()&&!t.revive()&&r>=4&&!m.demo){
            int roll=random.nextInt(100);
            secret=roll<5?ECHO:roll<8?SILENT:roll<11?LAUGH:roll<14?WHISPER:roll<17?PIKKE:roll<20?CHEER:NORMAL;
        }
        int notice=m.custom.current.notice();
        if(notice!=0||((m.custom.current.flags()&Custom.READ)!=0&&m.custom.color(t)>0)){
            secret=NORMAL;
            if(notice==Custom.RARE&&!t.revive()&&r>=4&&r!=14){
                // All of these can play on both regular and short ST routes.
                int variant=m.styling.nextInt(4);
                secret=switch(variant){case 0->PIKKE;case 1->SILENT;case 2->CHEER;default->NORMAL;};
            }
            if(notice!=0&&t.hit())return;
        }
        if(forcedRank>=0)rank=forcedRank;
        else if(secret==NORMAL&&r>=4){
            int k=random.nextInt(1000);
            rank=k<(t.hit()?294:10)?2:k<(t.hit()?705:205)?1:0;
        }
    }
    int pick(int base,int count){
        int n=base+random.nextInt(count);
        if(n==last[base]&&count>1)n=base+(n-base+1+random.nextInt(count-1))%count;
        return last[base]=n;
    }
    void advance(int dt){
        remain=Math.max(0,remain-dt);shown=Math.max(0,shown-dt);
        if(shown==0)line=-1;
    }
    void say(Machine m,int i){
        if(m.speed!=0)return;
        if(remain>0&&line>=0&&PRIORITY[line]>PRIORITY[i]&&i>=14)return;
        line=i;remain=MS[i]+(i<14?110:30);shown=Math.max(830,remain);
        m.sound(FIRST+i);
    }
    static final int FINAL_CALL=44, BREATH_MS=120;
    private void countdown(Machine m){
        int i=pick(m.left==1?FINAL_CALL:42,2);
        // Wait only for this long take, including no-cue SPINs. Use the clip length,
        // never device latency, volume or the result of the draw.
        if(i==FINAL_CALL)m.span=Math.max(m.span,MS[i]+BREATH_MS);
        say(m,i);
    }
    // Only the final pair of stops is a real tenpai. Pseudo-spins lead to a restart.
    void stop(Machine m){
        if(m.run.route()==-2||m.repeat!=m.run.repeats())return;
        if((secret==SILENT||secret==ECHO)&&m.speed==0){reveal=secret;return;}
        if(m.custom.current.notice()!=Custom.MINA)say(m,pick(14,4));
    }
    void enter(Machine m){
        if(m.run==null||m.speed!=0)return;
        var t=m.run;
        switch(m.phase){
            case PRE -> {
                if(t.rush()&&(m.left==3||m.left==1)){
                    countdown(m);
                }
            }
            case SPIN -> {
                if(m.repeat!=0)return;
                if(secret==LAUGH){reveal=LAUGH;say(m,50);}
                else if(t.rush()&&t.cue()==0&&(m.left==1||m.left==3)&&t.route()==-2)
                    countdown(m);
                else if(!t.rush()&&secret==NORMAL&&m.custom.color(t)>=3&&m.custom.color(t)<=4&&m.custom.current.notice()==0&&random.nextInt(100)<55){
                    int i=pick(m.custom.color(t)==3?28:30,2);
                    if(t.repeats()==0&&MS[i]>(t.route()==-2?1400:1050))return;
                    say(m,i);
                }
            }
            case REPEAT -> {
                if(m.custom.current.notice()!=Custom.MINA&&!repeatCall&&remain==0&&(m.repeat==t.repeats()||random.nextInt(100)<35)){
                    repeatCall=true;say(m,pick(24,4));
                }
            }
            case PAUSE -> {
                if(reveal==ECHO)say(m,54);
                else if(secret==WHISPER){reveal=WHISPER;say(m,51);}
            }
            case TITLE -> {
                if(reveal==ECHO)say(m,55);
                else if(secret==PIKKE){reveal=PIKKE;say(m,53);}
                else if(rank==2)say(m,pick(21,3));
                else if(rank==1)say(m,pick(18,3));
                else if(!t.rush()&&secret==0&&t.route()>=0&&(m.custom.current.flags()&Custom.SIMPLE)==0&&random.nextInt(100)<22)say(m,pick(32,3));
            }
            case PUSH -> {
                if(secret!=CHEER&&(m.demo||random.nextInt(100)<65))say(m,pick(35,3));
            }
            case REVIVE -> say(m,pick(38,2));
            case ENTER -> say(m,pick(40,2));
            case DUEL -> say(m,m.mineral?46:pick(46,2));
            case PROMOTE -> say(m,pick(48,2));
            default -> {}
        }
    }
    void beforePush(Machine m,int prev){
        if(m.phase==PAUSE&&reveal==ECHO){
            if(prev<100&&m.age>=100)m.sound(29);
            if(prev<330&&m.age>=330)m.sound(30);
        }
        if(secret!=CHEER||reveal==CHEER||m.phase!=ACTION||m.speed!=0)return;
        int at=m.span-(m.run.cut()?700:1650);
        if(prev<at&&m.age>=at){reveal=CHEER;say(m,52);}
    }
    void demo(Machine m,int i){
        m.demo=true;m.prior=m.stage;
        forced=i<=SILENT?i:0;forcedRank=i==7?1:i==8?2:0;
        boolean hit=i!=0&&i!=7;
        m.run=new Machine.Ticket(hit,false,8,0,2,0,5,false,hit,false,true,-1,18);
        m.compose();
    }
}
