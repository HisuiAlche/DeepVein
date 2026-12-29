package vein;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import static vein.Machine.Phase.*;

/** Only the client stores preferences. Each accepted entry holds an immutable presentation plan. */
final class Custom {
    static final int WARN=1,READ=2,LAMP=4,MINA=8,RARE=16,SIMPLE=32,BELL=64,ALL=127;
    static final int COMMAND=1024;
    static final String[] NAME={"先バレ","先読みチャンス","一発告知","ミナ告知","プレミアアップ","シンプル"};
    static final String[] TIP={"入賞時に紅い光と専用音","色付き保留を厳選","右上の星が光れば大当り","ミナがそっと耳打ち","違和感と虹のカットが増加","弱い予告を抑えて図柄に集中"};
    int sample=-1;
    static final String[] POINT={"紅い光と二連音","金色の保留に注目","右上の星に注目","リーチで耳打ち","虹色の鉱石が出現","弱い予告を省略"};
    int flags;
    boolean open,failed;
    private Path path;
    static boolean valid(int mask){return (mask&~ALL)==0&&((mask&BELL)==0||(mask&LAMP)!=0);}
    boolean on(int flag){return (flags&flag)!=0;}
    void load(Path file){
        path=file;flags=0;failed=false;
        try{
            int mask=Integer.parseInt(Files.readString(path).trim());
            if(!valid(mask))throw new IllegalArgumentException();
            flags=mask;
        }catch(NoSuchFileException ignored){}
        catch(IOException|SecurityException|IllegalArgumentException ex){failed=true;}
    }
    void save(){
        if(path==null)return;
        try{
            Path dir=path.toAbsolutePath().getParent();Files.createDirectories(dir);
            Path tmp=Files.createTempFile(dir,"vein-",".tmp");
            try{
                Files.writeString(tmp,flags+"\n");
                try{Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
                catch(AtomicMoveNotSupportedException ex){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
            }finally{Files.deleteIfExists(tmp);}
            failed=false;
        }catch(IOException|SecurityException e){failed=true;}
    }
    void change(Machine m,int slot){
        if(slot==6)flags=0;
        else if(slot==2)flags=on(BELL)?flags&~(BELL|LAMP):flags|(on(LAMP)?BELL:LAMP);
        else if(slot>=0&&slot<6)flags^=1<<slot;
        else return;
        save();send(m);
    }
    void send(Machine m){if(m.remote!=null)m.remote.accept(COMMAND+flags);}
    boolean receive(int key){
        if(key<COMMAND||key>COMMAND+ALL)return false;
        int mask=key-COMMAND;
        if(valid(mask))flags=mask;
        return true;
    }
    record Plan(int flags,int notice,int color,boolean quiet){
        boolean bell(){return (flags&BELL)!=0;}
    }
    static final Plan DEFAULT=new Plan(0,0,-1,false);
    static Plan choose(Machine.Ticket t,int mask,Random rng){
        if(mask==0)return DEFAULT;
        // Select the early signal family independently of the prize. Its conditional
        // reliability must survive enabling all the later guaranteed signals.
        boolean hit=t.hit(),st=t.rush(),reach=t.route()>=-1;
        int early=mask&(WARN|READ);
        if(early==(WARN|READ))early=rng.nextBoolean()?WARN:READ;
        int roll=rng.nextInt(10000);
        boolean warn=early==WARN&&reach&&roll<(hit?(st?4700:5600):(st?1960:565));
        boolean read=early==READ&&reach&&roll<(hit?(st?5300:6400):(st?2140:675));
        int notice=0;
        if(warn)notice=WARN;
        else if(hit&&!read){
            if((mask&LAMP)!=0&&rng.nextInt(100)<42)notice=LAMP;
            else if((mask&MINA)!=0&&rng.nextInt(100)<53)notice=MINA;
            else if((mask&RARE)!=0&&rng.nextInt(100)<68)notice=RARE;
        }
        boolean simple=(mask&SIMPLE)!=0;
        int color=t.color();
        if((mask&READ)!=0)color=read?Math.max(2,color):0;
        else if(simple&&color<3)color=0;
        return new Plan(mask,notice,color,simple&&t.cue()>0&&t.cue()<=3);
    }

    final IdentityHashMap<Machine.Ticket,Plan> waiting=new IdentityHashMap<>();
    Plan current=DEFAULT;
    int pulse;
    boolean lit,whisper,prism,quiet;
    int color=-1;
    int color(Machine.Ticket t){return color<0?t.color():color;}
    int level(Machine.Ticket t,int pos){
        var p=waiting.get(t);
        int c=p==null?t.color():p.color();
        if(p!=null&&(p.flags()&READ)!=0)return c;
        return t.seed()%3==0?c:Math.max(0,c-pos);
    }
    void register(Machine m,Machine.Ticket t,Plan plan){
        if(plan!=DEFAULT)waiting.put(t,plan);
        if(plan.notice()==WARN){
            pulse=1120;m.sound(Sfx.VEIN);
        }else{
            boolean high=m.visible(t,m.stock.size()-1)>=3;
            m.sound(high?5:0);if(high)m.flash=530;
        }
    }
    void start(Machine m){
        var plan=waiting.remove(m.run);
        current=plan==null?DEFAULT:plan;
        if(m.chain==6&&m.run.rush()&&current.notice()!=0&&current.notice()!=WARN)
            current=new Plan(current.flags(),0,current.color(),current.quiet());
        quiet=current.quiet();color=current.color();lit=whisper=prism=false;
    }
    void phase(Machine m){
        whisper=prism=false;
        if(m.phase==STRIKE||m.phase==WIN||m.phase==RETURN||m.phase==IDLE)lit=false;
        if(m.phase==SPIN&&m.repeat==0&&current.notice()==LAMP){
            lit=true;if(current.bell())m.sound(Sfx.STAR);
        }
        if(m.phase==REACH&&current.notice()==MINA){
            whisper=true;m.mina.say(m,51);
        }
        if(current.notice()==RARE&&m.phase==REACH&&(m.mina.secret==0||m.speed!=0)){
            prism=true;m.sound(Sfx.STAR);
        }
    }
    // Only display data. Never send options, pending notices or future triggers.
    int display(int alert,boolean pre){
        return alert|(pulse<<10)|(lit?1<<21:0)|(whisper?1<<22:0)|(prism?1<<23:0)|(pre&&quiet?1<<24:0);
    }
    static boolean legal(int bits,int phase){
        return bits>=0&&bits<(1<<25)&&(bits&1023)<=950&&((bits>>10)&2047)<=1120
            &&Integer.bitCount((bits>>21)&7)<=1&&((bits&(6<<21))==0||phase==REACH.ordinal())
            &&((bits&(1<<24))==0||phase==PRE.ordinal());
    }
    void mirror(int bits){
        pulse=(bits>>10)&2047;lit=(bits&(1<<21))!=0;whisper=(bits&(1<<22))!=0;
        prism=(bits&(1<<23))!=0;quiet=(bits&(1<<24))!=0;color=-1;
    }
}
