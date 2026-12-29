package vein;
import static vein.Verify.check;
import java.util.*;
import java.nio.file.*;
import java.io.*;
import javax.imageio.ImageIO;
public class ChipTest {
    static final String BASE="[economy]\ncurrency_mode=denomination\n[currency]\n1=a:b\n64=a:c\n4096=a:d\n[bet]\nallowed=1,64,4096\n";
    static Chips chips(String s)throws Exception{return Chips.parse(s.lines().toList());}
    static void spend(Chips c,int stake,long[] old,long... expected){
        var next=old.clone();
        boolean ok=c.spend(old,stake,true,d->{for(int i=0;i<d.length;i++)next[i]+=d[i];return true;});
        check(ok==!Arrays.equals(old,expected)&&Arrays.equals(next,expected),"payment "+Arrays.toString(old)+" -> "+Arrays.toString(next));
    }
    public static void main(String[] args)throws Exception{
        Machine[] runs=new Machine[3];
        for(int i=0;i<3;i++){
            Machine a=runs[i]=new Machine(76170);a.stake=1<<(6*i);a.multi=true;
            a.ledger=new Rules.Ledger(a.stake,n->true,n->{});
        }
        for(int i=0;i<10000;i++)for(Machine a:runs){
            a.fire();while(a.busy())Verify.step(a);
            var b=runs[0];
            check(a.run.equals(b.run)&&a.left==b.left&&a.balls==b.balls&&a.ledger.due()/a.stake==b.ledger.due(),"same game "+i);
        }
        System.out.println("10000 matched spins at each of 1 / 64 / 4096 including ST, balls and normalized ledger");
        Chips c=chips(BASE);
        spend(c,1,new long[]{0,1,0},63,0,0);spend(c,1,new long[]{0,0,1},63,63,0);
        spend(c,64,new long[]{0,0,1},0,63,0);spend(c,64,new long[]{64,0,0},0,0,0);
        spend(c,4096,new long[]{0,64,0},0,0,0);spend(c,4096,new long[]{64,63,0},0,0,0);
        spend(c,4096,new long[]{63,63,0},63,63,0);
        spend(c,1,new long[]{192,0,0},191,0,0);spend(c,1,new long[]{128,1,0},127,1,0);
        spend(chips(BASE+"[economy]\nauto_exchange=false"),1,new long[]{0,0,1},0,0,1);
        check(c.spend(new long[]{64,0,1},64,true,d->d[0]==-64),"fallback");
        for(String s:List.of(BASE+"default=2",BASE.replace("1=a:b","1=a:c"),BASE.replace("1=a:b","2=a:b"),
          BASE.replace("64=a:c","65=a:c"),BASE.replace("1=a:b","0=a:b"),BASE.replace("1=a:b","-1=a:b"),
          BASE.replace("1=a:b","1=a:b\n01=a:k"),BASE.replace("64=a:c","64=UPPER"),
          BASE.replace("64=a:c","4294967296=a:c"),BASE.replace("1,64,4096","1,1"),BASE.replace("1,64,4096","3"))){
            try{chips(s);throw new AssertionError("accepted "+s);}catch(IOException good){check(good.getMessage().contains("["),"section");}
        }
        check(c.migrate("",0,2)==1&&Chips.DEFAULT.migrate("",0,2)==5,"legacy rate");
        check(chips(BASE.replace("1,64,4096","4096,1,64")).migrate(c.identity,64,0)==64,"order");
        check(chips(BASE.replace("1,64,4096","1")).migrate(c.identity,64,0)==1,"restricted");
        Machine.Ticket hit=new Machine.Ticket(true,false,5,0,2,0,7,false,true,false,false,-1,0);
        Machine.Ticket miss=new Machine.Ticket(false,false,-1,0,2,0,3,false,false,false,false,-1,0);
        long[] paid={0};
        var l=new Rules.Ledger(64,x->true,n->paid[0]+=n);
        for(int i=0;i<4;i++)l.reserve();l.start(miss);l.close();check(paid[0]==192&&l.invested==256,"parked");
        for(int unit:new int[]{50,75,150})for(int bet:new int[]{1,64,4096,Integer.MAX_VALUE}){
            paid[0]=0;l=new Rules.Ledger(bet,unit,n->true,n->paid[0]+=n);l.reserve();l.start(hit);
            for(int j=0;j<17;j++)l.credit();l.close();l.close();
            check(paid[0]==(long)bet*(1500/unit),"single close");
            if(unit==75&&bet==4096)check(paid[0]==81920,"4096 x 20");
        }
        Machine m=new Machine(88);m.mount();m.multi=true;m.stake=4096;m.balance=m.total=123456789012L;
        m.refund=81920;m.invested=1L<<33;m.pending=1L<<32;
        var wire=Packed.decode(Packed.encode(RelayState.capture(m,true,new int[6])));Machine copy=new Machine(1);copy.mount();RelayState.apply(wire,copy);
        check(copy.multi&&copy.total==m.total&&copy.balance==m.balance&&copy.refund==81920&&copy.invested==m.invested&&copy.pending==m.pending,"long wire");
        int[] guest=RelayState.spectator(wire);for(int j=92;j<100;j++)check(guest[j]==0,"privacy");
        check(guest[73]==0&&guest[81]==0,"privacy low");
        Random random=new Random(17);
        for(int i=0;i<50000;i++){
            long[] stock={random.nextInt(100),random.nextInt(100),random.nextInt(3)};
            int amount=i%2==0?c.bets[i%3]:random.nextInt(10000)+1;
            long total=stock[0]+stock[1]*64+stock[2]*4096;
            boolean ok=c.spend(stock,amount,i%2==0,d->{
                check(d[0]+64*d[1]+4096*d[2]==-amount,"conservation");
                for(int j=0;j<3;j++)check(d[j]+stock[j]>=0,"no negative");
                return true;});
            check(ok==(total>=amount),"random cost");
        }
        m.balance=m.total=4161;m.invested=64;m.stake=64;m.refund=1280;m.heldBalls=1500;m.pending=0;m.remote=k->{};
        Dashboard dash=new Dashboard();dash.token="試験コイン";
        var dir=Files.createDirectories(Path.of("qa"));
        ImageIO.write(dash.render(m),"png",dir.resolve("chip64.png").toFile());
        m.checking=true;ImageIO.write(dash.render(m),"png",dir.resolve("settle64.png").toFile());
        System.out.println("Chips: denomination examples, migration, malformed INI, 50/75/150, 4096 x 20, 64-bit wire, privacy and 50000 payments OK");
    }
}
