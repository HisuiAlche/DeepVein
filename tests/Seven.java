package vein;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import static vein.Machine.Phase.*;
class Seven{
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    static void hit(Machine m,int previous,boolean result,boolean up){
        m.chain=previous;m.left=previous==0?0:1;
        m.run=new Machine.Ticket(result,previous!=0,previous==0?6:14,3,2,0,5,false,true,up,false,-1,9);
        m.compose();
    }
    static void until(Machine m, Machine.Phase p){
        for(int k=0;k<100&&m.phase!=p;k++)Verify.step(m);
        check(m.phase==p,"wanted "+p+" now "+m.phase);
    }
    static void storage()throws Exception{
        Path tmp=Files.createTempDirectory("seven");
        Machine practice=new Machine(6);practice.mount();practice.practice(100);
        practice.journal.client(UUID.randomUUID());practice.journal.profile=tmp.resolve("practice");
        hit(practice,0,true,false);until(practice,WIN);
        check(practice.journal.unlocked==0&&!Files.exists(practice.journal.profile),"practice lock");
        Set<Integer> pages=new HashSet<>();
        for(int i=0;i<10;i++){practice.paidCount=i*10;check(pages.add(practice.page()),"intro duplicate");}
        Machine desktop=new Machine(8);desktop.mount();desktop.practice(100);desktop.journal.load(tmp.resolve("desktop"));
        hit(desktop,0,true,false);until(desktop,WIN);
        check(desktop.journal.unlocked==1&&Files.exists(desktop.journal.profile),"standalone save");
        var user=new UUID(123,72);var other=new UUID(123,73);
        Machine a=new Machine(34);a.mount();a.journal.attach(tmp,user,"overworld",41);
        hit(a,6,true,false);
        until(a,PUSH);
        int[] pending=RelayState.capture(a,true,new int[0]);
        check((pending[18]&523)==0&&pending[60]==6&&pending[79]>>7==0,"early reveal");
        a.fire();until(a,WIN);check(a.chain==7&&Journal.lit(a)==6,"hush");
        a.tick(359);check(Journal.lit(a)==6,"premature");a.tick(1);check(Journal.lit(a)==7,"slot");
        var local=new Machine(9);local.mount();local.remote=k->{};local.journal.load(tmp.resolve("mirror.txt"));
        int[] own=RelayState.capture(a,true,new int[]{Sfx.LATCH+1,Sfx.HUSH+1,113});
        check(RelayState.valid(own),"snapshot");var guest=RelayState.spectator(own);
        check(guest[79]>>7==0&&guest[49]==Sfx.LATCH+1&&guest[50]==0&&guest[51]==0,"privacy");
        RelayState.apply(own,local);check(local.journal.unlocked==127&&local.chain==7,"own");
        Journal restart=new Journal(4);restart.load(tmp.resolve("mirror.txt"));check(restart.unlocked==127,"mirror");
        until(a,IDLE);check(a.left==12&&a.balls==1500&&a.chain==7,"ST restored");
        var next=new Journal(2);next.attach(tmp,user,"overworld",42);
        check(next.unlocked==127&&next.tableWins==0,"independent records");
        var stranger=new Journal(3);stranger.attach(tmp,other,"overworld",41);
        check(stranger.unlocked==0&&stranger.tableWins==1&&stranger.tableBest==7,"shared table");
        hit(a,6,false,false);until(a,EXIT);check(a.chain==6&&a.left==0,"keep result");until(a,IDLE);
        check(a.chain==0&&a.journal.tableWins==1,"reset");
        hit(a,9,true,false);until(a,BONUS);check(a.chain==10&&a.journal.unlocked==1023,"end");
        until(a,IDLE);check(a.left==12&&a.chain==10&&a.balls==3000,"end re-entry");
        for(int n=0;n<1000;n++){
            Machine v=new Machine(n);hit(v,0,true,true);
            if(!v.late)continue;
            until(v,PROMOTE);check(v.chain==1&&v.paidCount==30,"upgrade");until(v,IDLE);
            check(v.balls==1500&&v.chain==1,"duplication");break;
        }
        var j=new Journal(2);int p=0,q=0,rare=0;
        for(int i=1;i<=10000;i++){
            int e=j.select(i);check(e!=p&&e!=q,"replay");if(e==13)rare++;q=p;p=e;
        }
        check(rare>0,"rare");
        System.out.println("Profiles, table history, re-open, upgrade, ST reset, seventh reveal, 10th continuation, last two excluded OK");
    }
    static void screens()throws Exception{
        Files.createDirectories(Path.of("qa"));
        Machine a=new Machine(31);a.mount();a.practice(100);
        var d=new Dashboard();var lcd=d.cabinet.lcd;
        d.key(a,'D');d.key(a,'G');check(a.menu==3,"album");
        ImageIO.write(lcd.render(a),"png",Path.of("qa/locked.png").toFile());
        d.key(a,'P');d.key(a,'B');check(!a.album.song,"locked song");
        for(char c:"YHK".toCharArray()){
            d.key(a,c);var v=a.view;check(v.demo&&v.journal.preview,"demo");
            if(c!='K')until(v,PUSH);
            if(c=='H'){until(v,EXIT);check(v.chain==6,"failure demo");}
            else{until(v,WIN);check(v.chain==(c=='K'?10:7),"win demo");}
            until(v,IDLE);d.key(a,27);check(a.balance==100&&a.journal.unlocked==0&&a.spins==0,"demo reward");
            d.key(a,'G');
        }
        a.journal.unlocked=1023;d.key(a,'4');d.key(a,'B');check(a.album.song,"song");
        ImageIO.write(lcd.render(a),"png",Path.of("qa/album.png").toFile());
        d.key(a,10);check(a.album.full,"open");d.key(a,27);d.key(a,27);
        for(int i=2;i<=13;i++){
            Journal.demo(a,i,true,false);Machine v=a.view;until(v,WIN);v.journal.episode=i;until(v,ROUND);
            for(int r=1;r<=10;r++){
                for(int k=0;k<5;k++)v.award();
                v.tick(2300);lcd.render(a);v.tick(460);
                var img=lcd.render(a);
                if(r==7||r==1)ImageIO.write(img,"png",Path.of("qa/"+i+"-"+r+".png").toFile());
                if(i==6&&r==7)ImageIO.write(d.render(a),"png",Path.of("qa/cab.png").toFile());
                for(int k=0;k<5;k++)v.award();
            }
            check(v.phase==BONUS,"bonus");
            lcd.render(a);
        }
        System.out.println("120 story pages, locked and open album, song, 3 demo branches and cabinet OK");
    }
    public static void main(String[] args)throws Exception{storage();screens();}
}
