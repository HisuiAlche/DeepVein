package vein;
import static vein.Prizes.*;
import static vein.Verify.check;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
public class PrizeTest {
    public static void main(String[] args)throws Exception{
        var file=Files.createTempFile("prizes",".ini");
        try{
            Files.writeString(file,"[economy]\ntoken=minecraft:emerald\n");
            check(Prizes.read(file).size()==3,"legacy ini");
            check(Prizes.read(file,"minecraft:emerald").size()==2,"no self exchange on existing worlds");
            Files.writeString(file,"[exchange]\noffer=minecraft:stick, 12, 7\n[hall]\nnotify_ten=true\n");
            check(Prizes.read(file).equals(List.of(new Offer("minecraft:stick",12,7))),"price and quantity");
            for(String bad:new String[]{"a:b,-1,1","a:b,2,65","a:b,1","deepvein:pikke_plush,2,1","a:b,9999999999999,2"}){
                Files.writeString(file,"[exchange]\noffer="+bad);
                try{Prizes.read(file);throw new AssertionError("accepted "+bad);}catch(java.io.IOException|NumberFormatException expected){}
            }
        }finally{Files.deleteIfExists(file);}
        var state=demo();for(int i=0;i<3;i++){
            var locked=new State(GOAL[i]-1,0,100,"",List.of(),true);
            check(locked.check(i)==LOCKED&&state.check(i)==OK,"milestone");
            state=state.demoTake(i);check(state.check(i)==TAKEN,"claimed once");
        }
        var m=new Machine(123);m.mount();m.practice(100);
        var d=new Dashboard();d.key(m,'P');var v=d.shop;
        long balance=m.balance;int record=m.journal.record;
        check(v!=null&&v.state.best()==10,"preview");
        Path dir=Files.createDirectories(Path.of("qa"));
        ImageIO.write(v.render(),"png",dir.resolve("gifts.png").toFile());
        d.down(m,120+702,100+355);check(v.index==1&&v.state.claimed()==0,"preview selection");
        d.key(m,10);check(v.state.claimed()==2&&v.state.balance()==50,"claim");
        ImageIO.write(v.renderAt(.42),"png",dir.resolve("gift-success.png").toFile());
        d.key(m,27);d.key(m,'2');check(v.result==TAKEN,"repeat denied");
        d.key(m,27);d.key(m,'6');d.key(m,10);check(v.state.balance()==20,"cost");
        d.key(m,27);d.key(m,'6');check(v.result==SHORT,"insufficient");
        d.key(m,27);d.key(m,27);check(d.shop==null&&m.balance==balance&&m.journal.record==record&&m.spins==0,"isolated");
        var many=new State(5,1,3,"a",Collections.nCopies(36,new Offer("a",2,1)),true);
        v=new PrizeView(many,false,()->{});v.key(37);v.key('6');check(v.index==38,"page wrap");
        int[] sent={0};v.submit=i->sent[0]++;v.confirm();v.confirm();check(sent[0]==1,"single submission");
        System.out.println("Shop catalog, invalid entries, 3/7/10 milestones, trial, tabs, confirmation, repeat guard and balance OK");
    }
}
