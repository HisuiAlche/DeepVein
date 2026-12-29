package vein;

import java.util.*;
import static vein.Machine.Phase.*;
import static java.lang.Math.*;

// Fixed size visual snapshot. No user text, file names, texture data or executable commands.
final class RelayState {
    // Only on the private OPEN frame. MANAGE uses its own layout.
    static final int SEAT_NOTICE=99;
    // Bits 0..2 of word 98 remain the currency flags. Higher bits were unused.
    static final int GAP_SHIFT=3;
    static final int SIZE=100,STOP=-1,JOIN=-2,IDLE_FRAME=0,LIVE=1;
    static int[] capture(Machine root,boolean live,int[] cues){
        Machine m=root.active();var t=m.run;Playfield b=root.activeBoard();
        int[] a=new int[SIZE];
        a[0]=live?LIVE:IDLE_FRAME;
        a[1]=m.phase.ordinal();a[2]=m.age;a[3]=m.span;a[4]=m.stage;a[5]=m.repeat;a[6]=m.left;
        a[7]=m.seq;a[8]=(int)(m.clock*1000);a[9]=m.bonusPaid;
        for(int i=0;i<3;i++)a[10+i]=m.digits[i];
        if(t!=null){
            a[13]=t.route();a[14]=t.cue();a[15]=m.custom.color(t);a[16]=t.digit();a[17]=t.stage();
            a[18]=(t.hit()?1:0)|(t.revive()?2:0)|(t.rush()?4:0)|(t.upgrade()?8:0)|(m.pressed?16:0);
        }else{a[13]=-2;a[16]=1;a[17]=-1;}
        // Do not send a hidden upgrade or its final RUSH flag before the reveal.
        if(m.late&&m.phase!=PROMOTE&&m.target<100)a[18]&=~8;
        if(m.paying()||m.phase==BONUS)a[18]|=(m.big?32:0);
        if(m.contest())a[18]|=m.enemy<<7;
        if(m.target==100||m.big&&m.paying())a[18]|=512;
        // Only the current subtitle and already revealed animation cross the wire.
        a[18]|=(m.mina.line+1)<<10 | m.mina.reveal<<17;
        // Never replicate the seventh outcome ahead of the actual decision.
        if(m.chain==6&&m.high()&&switch(m.phase){
            case SHIFT,PRE,SPIN,REPEAT,REACH,PAUSE,BRANCH,TITLE,ACTION,CUT,PUSH->true;
            default->false;
        })a[18]&=~(1|2|8|512);
        a[19]=b.power;a[20]=b.shots;a[21]=b.entries;a[22]=root.spins;a[23]=root.wins;a[24]=root.balls;
        a[25]=b.live.size();
        int j=26;for(var ball:b.live)a[j++]=((int)ball.x<<16)|(int)ball.y&65535;
        a[48]=live?m.music():-1;
        if(live)System.arraycopy(cues,0,a,49,min(6,cues.length));
        Machine holds=m.custom.sample>=0?m:root;
        a[55]=holds.stock.size();j=56;
        for(var q:holds.stock){a[j]=holds.visible(q,j-56);j++;}
        a[60]=m.chain;a[61]=root.auto?1:0;a[62]=m.demo?1:0;a[63]=b.gate>0?1:0;
        for(int i=0;i<2;i++)a[64+i]=(int)(b.wheels[i].angle*10000);
        a[66]=(int)(b.wings*1000);a[67]=(int)(b.closeTime*1000);
        a[68]=m.target;a[69]=m.paidCount;a[70]=b.prizeGlow>0?1:0;a[71]=m.compare?1:0;
        a[72]=m.stake;a[73]=(int)m.balance;a[74]=m.setting;a[75]=root.checking?1:0;
        a[76]=m.flash;a[77]=m.custom.display(m.alert,m.phase==PRE);a[78]=m.parked.size();a[79]=(m.prior&7)|(m.journal.episode<<3)|(m.journal.unlocked<<7);
        root.refresh();
        a[80]=root.heldBalls;a[81]=(int)root.invested;a[82]=(int)root.pending;a[83]=(int)root.refund;
        a[92]=(int)(m.balance>>>32);a[93]=(int)(root.invested>>>32);a[94]=(int)(root.pending>>>32);a[95]=(int)(root.refund>>>32);
        Hall.put(a,96,m.total);a[98]=(m.multi?1:0)|(m.exactOnly?2:0)|(m.noRoom?4:0)|(root.currentGap()<<GAP_SHIFT);
        a[84]=root.bankReserved;a[85]=m.pageTime;a[86]=m.missed;a[87]=root.unit;
        if(m.bowlScene()){
            m.position();
            a[88]=1+m.orb.diagonal;
            a[89]=(int)round(m.orb.x*1000);a[90]=(int)round(m.orb.y*1000);
            a[91]=((int)round(m.orb.z*1000)<<10)|(int)min(1023,round(m.orb.speed*64));
            // Constant roll window. Do not reveal the remaining time to the hole.
            if(m.rolling())a[3]=7000;
        }
        return a;
    }
    // Cue slots encode id+1. Only mechanical and effect cues are public.
    static int[] spectator(int[] player){
        int[] a=player.clone();
        a[79]&=127;a[73]=a[74]=0;Arrays.fill(a,80,85,0);Arrays.fill(a,92,SIZE,0);
        a[48]=-1;
        for(int i=49;i<55;i++)if(!Sfx.audibleNearby(a[i]-1))a[i]=0;
        return a;
    }
    static boolean valid(int[] a){
        if(a.length!=SIZE||a[0]<STOP||a[0]>1)return false;
        if(a[0]==STOP)return true;
        if(a[SEAT_NOTICE]!=0&&a[SEAT_NOTICE]!=1)return false;
        if(a[87]!=50&&a[87]!=75&&a[87]!=150)return false;
        if(a[1]<0||a[1]>=values().length||a[2]<0||a[2]>a[3]||a[3]<1||(a[3]>5000&&!(a[88]>0&&a[1]==IMPACT.ordinal()&&a[3]==7000))||
            a[4]<0||a[4]>6||a[5]<0||a[5]>3||a[6]<0||a[6]>12||a[8]<0||
            a[13]<-2||a[13]>=15||a[14]<0||a[14]>6||a[15]<0||a[15]>5||
            a[16]<1||a[16]>9||a[17]<-1||a[17]>6||a[19]<5||a[19]>100||
            a[25]<0||a[25]>22||a[48]<-1||a[48]>3||a[55]<0||a[55]>4)return false;
        if(a[66]<0||a[66]>1000||a[67]<0||a[67]>1000||a[68]<0||a[68]>100||a[69]<0||a[69]>a[68]||a[78]<0||a[78]>4)return false;
        if((a[18]>>>17)>Mina.SILENT||((a[18]>>>10)&127)>Mina.COUNT||((a[79]>>>3)&15)>13||(a[79]>>>7)>Journal.ALL||a[60]<0)return false;
        var phase=values()[a[1]];
        if(a[13]<0&&switch(phase){case BRANCH,TITLE,ACTION,PUSH,CUT,BLACKOUT,DECIDE->true;default->false;})return false;
        if(!Custom.legal(a[77],a[1]))return false;
        if(a[88]<0||a[88]>2||a[89]<-1000||a[89]>1000||a[90]<-1000||a[90]>1000||
           (a[91]>>10)<-260||(a[91]>>10)>200)return false;
        if(a[88]!=0){
            if(phase!=DUEL&&phase!=CHANCE&&phase!=IMPACT&&phase!=PROMOTE&&phase!=DEFEAT)return false;
            if(phase==IMPACT&&a[3]!=7000)return false;
        }else if((a[89]|a[90]|a[91])!=0)return false;
        if(phase==PRE&&a[14]==0)return false;
        for(int j=10;j<13;j++)if(a[j]<1||a[j]>9)return false;
        for(int j=49;j<55;j++)if(a[j]<0||a[j]>Sfx.STAR+1)return false;
        for(int j=56;j<60;j++)if(a[j]<0||a[j]>5)return false;
        return true;
    }
    static void apply(int[] a,Machine m){
        m.mineral=a[88]!=0;m.bowl=null;
        m.orb.diagonal=a[88]-1;m.orb.x=a[89]*.001;m.orb.y=a[90]*.001;
        m.orb.z=(a[91]>>10)*.001;m.orb.speed=(a[91]&1023)/64.;
        m.remoteGap=a[98]>>GAP_SHIFT;
        m.stake=a[72];m.balance=Integer.toUnsignedLong(a[73])|((long)a[92]<<32);m.total=Hall.get(a,96);m.multi=(a[98]&1)!=0;m.exactOnly=(a[98]&2)!=0;m.noRoom=(a[98]&4)!=0;m.setting=a[74];m.checking=a[75]!=0;
        m.heldBalls=a[80];m.invested=Integer.toUnsignedLong(a[81])|((long)a[93]<<32);m.pending=Integer.toUnsignedLong(a[82])|((long)a[94]<<32);m.refund=Integer.toUnsignedLong(a[83])|((long)a[95]<<32);m.bankReserved=a[84];m.pageTime=a[85];m.missed=a[86];m.unit=a[87];
        m.flash=a[76];m.alert=a[77]&1023;m.custom.mirror(a[77]);m.prior=a[79]&7;m.journal.episode=(a[79]>>>3)&15;
        if(m.remote!=null)m.journal.mirror(a[79]>>>7);
        m.phase=values()[a[1]];m.age=a[2];m.span=a[3];m.stage=a[4];m.repeat=a[5];m.left=a[6];
        m.seq=a[7];m.clock=a[8]*.001;m.bonusPaid=a[9];System.arraycopy(a,10,m.digits,0,3);
        int f=a[18];m.mina.line=((f>>>10)&127)-1;m.mina.reveal=f>>>17;m.pressed=(f&16)!=0;
        m.big=(f&32)!=0;m.late=(f&64)!=0;m.enemy=((f>>7)&3)%3;
        m.run=new Machine.Ticket((f&1)!=0,(f&4)!=0,a[13],a[14],a[15],m.repeat,a[16],(f&2)!=0,(f&512)!=0,(f&8)!=0,false,a[17],0);
        Playfield b=m.board;
        b.power=a[19];b.shots=a[20];b.entries=a[21];m.spins=a[22];m.wins=a[23];m.balls=a[24];
        b.live.clear();
        for(int i=0;i<a[25];i++){
            var q=new Playfield.Ball(0,false);q.x=a[i+26]>>16;q.y=a[i+26]&65535;b.live.add(q);
        }
        m.parked.clear();
        for(int j=0;j<a[78];j++)m.parked.add(m.run);
        m.stock.clear();
        for(int i=0;i<a[55];i++)m.stock.add(new Machine.Ticket(false,false,-2,0,a[56+i],0,1,false,false,false,false,-1,0));
        for(int i=0;i<2;i++)b.wheels[i].angle=a[64+i]*.0001;
        b.wings=a[66]*.001;b.closeTime=a[67]*.001;b.collect=m.collecting();b.locked=m.sealed();
        m.target=a[68];m.paidCount=a[69];b.prizeGlow=a[70]!=0?.2:0;m.compare=a[71]!=0;
        if(m.stake>0)m.last=m.spins==0?"クリックで発射":m.run.hit()?"大当り  ＋"+m.bonusPaid+" 玉":"ハズレ";
        m.chain=a[60];m.auto=a[61]!=0;m.demo=a[62]!=0;b.gate=a[63]==1?.3:0;
    }
    static float volume(double distance){
        return (float)(.20*pow(max(0,1-distance/14.),1.5));
    }
}
