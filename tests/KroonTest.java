package vein;
import java.util.*;
import java.nio.*;
import java.nio.file.*;
import static vein.Machine.Phase.*;
import static vein.Verify.check;
class KroonTest {
    static final int[] SEEDS={6,8,3,1};
    static Machine ticket(Economy.Account w,int i){
        var m=w.machine(1,770+i);m.board=new Playfield(i);m.balance=w.credit;
        Kroon k=new Kroon(SEEDS[i]);
        var p=new PromotionDraw(true,i==1||i==2,k.won(),k);
        check(m.ledger.reserve(),"reserve");
        m.stock.add(new Machine.Ticket(true,false,6,0,2,0,5,false,p.rush(),p.upgrade(),false,-1,21,p));
        m.start();return m;
    }
    static void run(int i,int cut,boolean push){
        var w=new Economy.Account(70);var m=ticket(w,i);
        boolean win=i<2,rush=i!=3,rolled=false,resume=false,joined=false;
        int reward=win?1500:450;
        check(m.ledger.remaining==reward,"award at start");
        if(cut!=0)check(m.ledger.reserve(),"pending");
        for(int n=0;n<6000&&m.busy();n++){
            if(m.phase==CHANCE){
                check(m.refund==(cut==0?6:7)&&m.target==30,"hidden prize");
                if(cut==1)break;
                if(push){m.trigger();m.trigger();check(m.rolling(),"push");}
            }
            if(m.rolling()){
                if(cut==2&&m.age>=1100)break;
                rolled=true;
                int[] a=RelayState.capture(m,true,new int[]{96,31});
                check(RelayState.valid(a)&&(a[18]&8)==0&&a[3]==7000&&a[68]==30,"wire reveal");
                int[] pub=RelayState.spectator(a);
                check(pub[49]==0&&pub[50]==31&&pub[48]==-1&&pub[83]==0,"privacy");
                check(Arrays.equals(pub,Packed.decode(Packed.encode(pub))),"packed");
                if(m.age>1150&&!joined){
                    var guest=new Machine(55);guest.mount();RelayState.apply(pub,guest);
                    check(guest.rolling()&&guest.bowl==null&&Math.abs(guest.orb.x-m.orb.x)<.001&&Math.abs(guest.orb.y-m.orb.y)<.001,"mid-game join");
                    joined=true;
                    pub[3]=7100;check(!RelayState.valid(pub),"time guard");pub[3]=7000;
                    pub[89]=1200;check(!RelayState.valid(pub),"position guard");
                }
            }
            if(m.phase==PROMOTE||m.phase==DEFEAT){
                check(win==(m.phase==PROMOTE),"outcome");
                if(cut==3)break;
            }
            if(m.collecting()&&m.paidCount==30&&m.target==100)resume=true;
            m.update(50);
        }
        if(cut==0)check(!m.busy()&&rolled&&joined&&resume==win&&m.balls==reward&&m.left==(rush?12:0)&&m.spins==1&&m.board.prizes==reward/15,"exit");
        else check(m.busy()&&m.ledger.reserved==1,"interrupted");
        m.ledger.close();m.ledger.close();check(w.credit==69+reward/75,"only one payout and pending refund");
    }
    static void physics(){
        int win=0,limit=0;int[] holes=new int[4];
        for(int s=1;s<=20000;s++){
            var b=new Kroon(s);holes[b.hole]++;
            if(b.won())win++;
            if(b.fallback)limit++;
            check(b.end<=5000&&b.end>0,"limit");
            var o=new Kroon.Ball();b.sample(o,b.end);
            check(Math.abs(o.x-Kroon.X[b.hole])<.001&&Math.abs(o.y-Kroon.Y[b.hole])<.001,"final cup");
        }
        check(limit==0&&Math.abs(win-10000)<300,"bias/fallback");
        System.out.println("Kroon 20000 V="+win+" fallback="+limit+" holes="+Arrays.toString(holes));
        var invalid=new Kroon(Double.NaN,0,.7);
        check(invalid.fallback&&invalid.hole>=0&&invalid.end<=5000,"invalid velocity");
        var stalled=new Kroon(Math.sqrt(28),0,0);
        check(stalled.hole>=0&&stalled.end<=5000,"orbit cap");
        var r=new SplittableRandom(456);
        for(int pct:new int[]{0,50,85}){
            int total=0,physical=0,success=0;
            for(int j=0;j<300000;j++){
                var d=PromotionDraw.choose(r.nextDouble()<.13,r,pct);
                if(d.challenge())total++;
                if(d.bowl()!=null){physical++;if(d.bowl().won())success++;check(d.upgrade()==d.bowl().won(),"physics");}
            }
            check(Math.abs(100.*physical/total-pct)<1&&Math.abs(success-physical*.5)<500,"selection");
            System.out.println("non-7 wins=300000 pct="+pct+" challenges="+total+" physical="+physical+" V="+success);
        }
    }
    static void extras()throws Exception{
        var p=Files.createTempFile("deepvein",".ini");
        try{
            Files.writeString(p,Rules.defaultIni().replace("=24","=0").replace("=50","=85").replace("second=5","second=4"));
            Rules.load(p);check(Rules.bowlPercent==85&&Rules.guestRadius==0&&Rules.guestPeriod==5,"config");
            Files.writeString(p,Rules.defaultIni().replace("=50","=86"));
            try{Rules.load(p);throw new AssertionError("ini");}catch(java.io.IOException ok){}
            Files.writeString(p,"[economy]\ntoken=x:y");Rules.load(p);check(Rules.bowlPercent==50&&Rules.guestPeriod==4,"defaults");
        }finally{Files.deleteIfExists(p);}
        var root=new Machine(2);root.mount();root.practice(100);
        for(int i=0;i<4;i++){
            root.command('G');root.album.click(root,160+240*i,636);var v=root.active();
            check(v.demo&&v.bowl.seed==SEEDS[i]&&v.late==(i<2),"shortcut");
            if(i==0)check(v.bowl.graze<0,"direct");
            if(i==1||i==2)check((v.bowl.grazed&(v.bowl.diagonal==0?5:10))!=0,"rim");
            root.command(27);check(root.view==null&&root.balls==0&&root.journal.unlocked==0,"isolation");
        }
        var dash=new Dashboard();dash.cabinet.zoom=true;
        dash.key(root,'G');dash.down(root,480,820);
        check(root.active().mineral&&root.active().bowl.seed==8,"album selection in dashboard");
        for(int n=0;n<400&&root.active().phase!=CHANCE;n++)root.update(40);
        dash.down(root,220,520);check(root.active().rolling()&&root.active().presses==1,"PUSH through LCD");
        dash.render(root);dash.key(root,27);
        var mix=new Sfx.Mix();var buf=new byte[24000];
        for(int dir:new int[]{1,201}){
            mix.roll=(120<<8)+dir;mix.fill(buf,-1,0,.84f,0);
            var samples=ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
            long l=0,r=0;
            while(samples.hasRemaining()){l+=Math.abs(samples.get());r+=Math.abs(samples.get());}
            check(dir==1?l>r*2:r>l*2,"pan");
        }
        var silent=new Sfx.Mix();silent.roll=120<<8;silent.fill(buf,-1,0,0,1);
        check(Arrays.equals(buf,new byte[buf.length]),"effect bus mute");
        int[] state=new int[RelayState.SIZE];
        Arrays.fill(state,Integer.MIN_VALUE);
        check(Arrays.equals(Packed.decode(Packed.encode(state)),state),"max");
        for(byte[] b:new byte[][]{new byte[Packed.HEADER+1],new byte[Packed.MAX+1],new byte[1],Arrays.copyOf(Packed.encode(state),34)})
            try{Packed.decode(b);throw new AssertionError("malformed");}catch(IllegalArgumentException ok){}
    }
    public static void main(String[] args)throws Exception{
        extras();
        for(int i=0;i<4;i++)for(int j=0;j<4;j++)for(boolean push:new boolean[]{false,true})run(i,j,push);
        physics();
        System.out.println("32 scenario combinations: physical payout, auto/PUSH, interrupted settlement, current-only join, codec, pan and demos OK");
    }
}
