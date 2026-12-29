package vein;
import java.util.*;
import javax.imageio.ImageIO;
import java.nio.file.*;
public class SeatNotice {
    static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    public static void main(String[] args)throws Exception{
        var font=Art.face("持ち玉の数、ご安心ください。",40);
        check(font.getPSName().equals("DeepVeinJP-Bold"),"embedded JP font");
        var ctx=new java.awt.font.FontRenderContext(null,true,true);
        for(String mark:new String[]{"。","、"}){
            var v=font.createGlyphVector(ctx,mark);
            var b=v.getVisualBounds();
            check(b.getCenterX()<15 && b.getCenterY()>-10 && b.getWidth()>3
                && Math.abs(v.getGlyphMetrics(0).getAdvance()-40)<1,"lower left "+mark);
        }
        check(Art.face("鯨",20).getFamily().equals(java.awt.Font.DIALOG),"external item fallback");
        var path=Files.createDirectories(Path.of("qa"));
        for(int unit:new int[]{50,75,150}){
            var m=new Machine(17);m.mount();m.practice(100);m.unit=unit;
            var d=new Dashboard();int[] count={0,0};
            d.notice=()->count[0]++;d.finish=()->count[1]++;
            int power=m.board.power;
            for(int k:new int[]{32,'A','L','D','P','G','S',37,39,'F','I'})d.key(m,k);
            for(int[] pt:new int[][]{{1060,1010},{1430,850},{600,500},{830,1004},{1030,740},{840,785}}){
                d.down(m,pt[0],pt[1]);d.move(m,1610,840);d.up(m,1610,840);
            }
            check(count[0]==0&&d.notice!=null&&!m.auto&&m.board.power==power&&!m.audio.open&&m.menu==0
                    &&m.balance==100&&m.spins==0&&!m.checking&&m.ledger.due()==0&&d.shop==null&&d.meter==null,"modal");
            d.hover(-1,-1);ImageIO.write(d.render(m),"png",path.resolve("notice-"+unit+".png").toFile());
            d.key(m,27);check(count[1]==1&&count[0]==0,"cancel");
            if(unit==50)d.key(m,10);
            else{d.down(m,840,740);d.up(m,840,740);}
            check(count[0]==1&&d.notice==null&&!m.auto&&m.board.shots==0,"accept");
            d.key(m,32);check(m.auto,"play enabled");
            var a=RelayState.capture(m,false,new int[0]);a[RelayState.SEAT_NOTICE]=1;
            check(RelayState.valid(a)&&Packed.decode(Packed.encode(a))[99]==1&&RelayState.spectator(a)[99]==0,"private flag");
        }
        System.out.println("SeatNotice: 50/75/150, OK, Enter, Esc, input isolation, private flag OK");
    }
}
