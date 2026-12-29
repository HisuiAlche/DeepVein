package vein;
import java.util.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import static vein.Machine.Phase.*;
import static vein.Verify.check;
public class HallTest {
    static void run(){
        int ten=0,wins=0,battles=0,spins=0;
        for(int u:new int[]{50,75,150})for(int stake:Rules.BETS){
            Machine m=new Machine(93+u+stake);m.hall=new Hall();m.setting=6;m.stake=stake;m.unit=u;
            m.ledger=new Rules.Ledger(stake,u,n->true,n->{});
            Hall h=m.hall;Hall.Edges edges=new Hall.Edges();
            long initial=0,total=0,normal=0;
            for(int i=0;i<12500;i++){
                m.fire();var t=m.run;
                if(!t.rush())normal++;
                if(t.hit()){total++;if(!t.rush())initial++;}
                int on=0,off=0,events=0;boolean battle=false;
                while(m.busy()){
                    if(edges.power(h.signal)){if(edges.powered)on++;else off++;}
                    if(edges.ten(h.current))events++;
                    check(!edges.ten(h.current),"duplicate");
                    check(Watch.scene(m,true)==Watch.WIN==h.signal,"status");
                    if(m.contest()){battle=true;check(h.signal,"promotion gap");}
                    if(m.phase==WIN)check(h.current==m.chain,"chain");
                    Verify.step(m);
                }
                if(battle)battles++;
                check(on==off&&on==(t.hit()?1:0)&&!h.signal,"continuous output");
                check(events==((t.hit()&&m.chain==10)?1:0),"tenth");ten+=events;
                check(h.net==m.difference()&&h.spins==m.spins&&h.normal==normal&&h.initial==initial&&h.wins==total,"account");
                check(h.len<=72&&h.change(h.len-1)==Rules.payout(t)-u,"history");
            }
            var frame=Packed.decode(Packed.encode(h.snapshot()));
            Hall copy=Hall.decode(frame,true);
            check(copy!=null&&copy.current==0&&!copy.signal&&copy.best==h.best&&Arrays.equals(h.points(),copy.points()),"restore");
            frame[1]=9999;check(Hall.decode(frame,false)==null,"limit");
            wins+=h.wins;spins+=m.spins;
        }
        check(ten>0&&battles>0,"coverage");
        System.out.printf("Hall %d spins, %d wins, %d promotion attempts, %d distinct tenth wins. 12 stake/exchange pairs, status, power continuity, history OK%n",spins,wins,battles,ten);
    }
    static void settlement(){
        int early=0,late=0,blank=0;
        for(int i=0;i<3500;i++){
            Machine m=new Machine(999+i);m.practice(1000);m.setting=6;
            for(int j=0;j<4;j++)m.queue();var h=m.hall;
            check(h.net==0&&h.spins==0,"reservation");int pay=0;
            if(i%4!=0){
                m.start();pay=Rules.payout(m.run);
                if(pay>0&&i%4==1){
                    while(!m.collecting())Verify.step(m);
                    for(int k=0;k<12;k++)m.award();
                    check(h.net==180-75&&h.signal,"partial");late++;
                }else if(pay>0)early++;
            }else blank++;
            h.close(m);m.ledger.close();h.close(m);
            check(h.net==(m.balance-1000)*75L&&h.wins==(pay>0?1:0)&&!h.signal&&h.current==0,"settle");
        }
        check(early>0&&late>0,"early");
        System.out.println("3500 closes, "+blank+" reservations only, "+early+" unrevealed awards, "+late+" partial payments OK");
    }
    static void display()throws Exception{
        var m=new Machine(1);m.mount();m.practice(100);var d=new Dashboard();
        d.down(m,1386,61);check(d.meter!=null,"counter");d.key(m,'G');check(d.sample,"sample");d.render(m);
        var dir=Files.createDirectories(Path.of("qa"));
        ImageIO.write(new MeterView().render(MeterView.sample(),true,true),"png",dir.resolve("counter.png").toFile());
        d.key(m,27);check(d.meter==null&&!m.checking&&m.hall.spins==0,"independent");
        d.key(m,'I');d.down(m,1410,918);check(d.meter==null,"click exit");
        var file=Files.createTempFile("hall",".ini");
        try{
            Files.writeString(file,"[economy]\ntoken=deepvein:token\n[spectator]\ndisplay=false\n[hall]\nnotify_ten=false\ncelebration_radius=0");
            Rules.load(file);check(Rules.celebration==0&&!Rules.notifyTen&&!Rules.guestDisplay,"off");
            Files.writeString(file,"[economy]\ntoken=deepvein:token");
            Rules.load(file);check(Rules.celebration==16&&Rules.notifyTen&&Rules.guestDisplay,"old ini");
        }finally{Files.deleteIfExists(file);}
        System.out.println("Report, demo isolation, legacy ini and silent settings OK");
    }
    public static void main(String[] args)throws Exception{run();settlement();display();}
}
