package vein;

import java.util.*;
import java.nio.file.*;
import static vein.Custom.*;
import static vein.Machine.Phase.*;
import static vein.Verify.check;

class CustomTest {
    static void profile()throws Exception{
        var dir=Files.createTempDirectory("dv14");var path=dir.resolve("a.txt");
        var a=new Machine(1);a.mount();a.practice(50);a.custom.load(path);
        var d=new Dashboard();d.down(a,1520,49);check(a.custom.open,"open");
        for(int i=0;i<6;i++)d.down(a,1340,165+116*i);
        check(a.custom.flags==63,"click");
        d.key(a,'3');check(a.custom.flags==ALL,"sound");
        d.key(a,27);check(!a.checking&&!a.custom.open,"close");
        d.key(a,'S');d.down(a,300,490);check(a.custom.open&&a.menu==0,"settings");
        var b=new Machine(2);b.mount();b.custom.load(path);check(b.custom.flags==ALL,"restart");
        var c=new Custom();c.load(dir.resolve("b.txt"));check(c.flags==0,"other user");
        var sent=new ArrayList<Integer>();b.remote=sent::add;b.custom.send(b);
        d.key(b,'C');d.key(b,'3');d.render(b);
        check(b.custom.flags==59&&sent.equals(List.of(COMMAND+127,COMMAND+59)),"local settings network");
        int old=b.setting;d.down(b,1600,170);check(b.view==null&&b.setting==old&&sent.size()==3,"no seat demo");
        for(int id:sent)check(c.receive(id),"round trip");
        check(c.flags==b.custom.flags&&!c.receive(COMMAND+128),"bounds");
        c.receive(COMMAND+BELL);check(c.flags==58,"invalid mask");
        d.key(b,'0');check(b.custom.flags==0,"reset");
        d.key(b,'L');check(b.audio.open&&!b.custom.open,"audio");
        Files.writeString(path,"1270");c.load(path);check(c.failed&&c.flags==0,"invalid file");
        Files.delete(path);Files.delete(dir);
        System.out.println("Custom profile, keyboard, pointer, persistence, seat commands, reset and invalid input OK");
    }
    static void cues(){
        var a=new Machine(551);a.mount();a.custom.flags=WARN;
        int[] emitted=new int[3];a.fx=k->{if(k==Sfx.VEIN)emitted[0]++;if(k==Sfx.STAR)emitted[1]++;if(k==100)emitted[2]++;};
        int singles=0;
        for(int j=0;j<10000;j++){
            a.queue();var t=a.stock.peekFirst();var p=a.custom.waiting.get(t);
            if(p.notice()==WARN)singles++;
            check(singles==emitted[0],"entry");
            for(int k=0;k<3;k++)a.visible(t,k);
            a.custom.flags=0;a.start();check(a.custom.current==p,"latch");
            while(a.busy())Verify.step(a);
            check(singles==emitted[0]&&a.custom.waiting.isEmpty(),"duplicate");
            a.custom.flags=WARN;
        }
        check(singles>100,"coverage");
        int[] before=emitted.clone();
        var g=new Machine(73);g.mount();
        for(int i=0;i<6;i++){
            a.custom.flags=LAMP;a.customDemo(i);
            var v=a.view;int laps=0;boolean seen=false;
            if(i==1){
                var frame=RelayState.capture(a,true,new int[0]);
                check(frame[55]==1&&frame[56]==4,"demo gold snapshot");
                var lcd=new Show().render(a);
                int gold=0;
                for(int y=558;y<590;y++)for(int x=92;x<124;x++)
                    if((lcd.getRGB(x,y)&0xffffff)==Art.ORBS[4])gold++;
                check(gold>25&&a.stock.isEmpty(),"visible gold, independent of live queue");
            }
            while(v.busy()&&laps++<1800){
                if(i==3&&v.custom.whisper||i==4&&v.custom.prism||i==2&&v.custom.lit||i==0&&v.custom.pulse>0||
                     i==1&&!v.stock.isEmpty()&&v.visible(v.stock.peekFirst(),0)>0||i==5&&v.custom.quiet)seen=true;
                var f=RelayState.capture(a,true,new int[]{Sfx.VEIN+1,101,Sfx.STAR+1});
                check(RelayState.valid(f),"frame "+i+" "+v.phase);
                var pub=Packed.decode(Packed.encode(RelayState.spectator(f)));
                check(pub[49]==121&&pub[50]==0&&pub[51]==122,"ambient");
                RelayState.apply(pub,g);
                check(g.custom.lit==v.custom.lit&&g.custom.whisper==v.custom.whisper&&g.custom.prism==v.custom.prism&&g.custom.pulse==v.custom.pulse,"mirror");
                if(v.phase==STRIKE||v.phase==MISS&&i==5)break;
                a.update(50);
            }
            check(seen&&laps<1800,"demo "+i);
            a.command(27);
            if(i==2)check(emitted[1]==before[1],"silent star");
        }
        check(emitted[2]==before[2]+1&&emitted[0]==before[0]+1&&emitted[1]==before[1]+1,"sfx");
        a.custom.flags=LAMP|BELL;a.customDemo(2);check(emitted[1]==before[1]+2,"bell");a.command(27);
        check(!Custom.legal(1<<22,SPIN.ordinal())&&!Custom.legal(-1,SPIN.ordinal()),"validation");
        for(int id:new int[]{Sfx.VEIN,Sfx.STAR}){
            var mx=new Sfx.Mix();mx.event(id);byte[] buf=new byte[192000];mx.fill(buf,-1,0,0,1);
            check(Arrays.equals(buf,new byte[buf.length]),"SE mute");
            mx.event(id);mx.fill(buf,-1,0,1,0);check(!Arrays.equals(buf,new byte[buf.length])&&mx.voices.isEmpty(),"SE sound");
        }
        System.out.println("10000 entries, "+singles+" single warnings, 6 custom demos, public LCD, audio isolation and lamp OK");
    }
    static void parity(){
        for(int setting=1;setting<=6;setting++){
            int seed=324675+setting;
            var x=new Machine(seed);var y=new Machine(seed);
            x.setting=y.setting=setting;
            for(int j=0;j<50000;j++){
                y.custom.flags=j%100<70?ALL:1<<(j%6);
                x.fire();y.fire();
                check(x.run.equals(y.run),"ticket");
                int ticks=0;
                while(x.busy()&&ticks++<90){
                    check(x.phase==y.phase,"phase");
                    Verify.step(x);Verify.step(y);
                }
                check(!x.busy()&&!y.busy()&&x.left==y.left&&x.balls==y.balls&&Arrays.equals(x.digits,y.digits),"outcome");
            }
        }
        System.out.println("300000 paired runs with live preference changes, tickets, phase ordering, ST and payouts identical");
    }
    public static void main(String[] args)throws Exception{profile();cues();parity();}
}
