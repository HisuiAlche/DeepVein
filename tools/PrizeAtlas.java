package vein;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
/** Bake the original cabinet artwork into static atlas sprites, once at build time. */
public class PrizeAtlas extends Art {
    BufferedImage img;
    Path dir;
    void start(int n){
        img=new BufferedImage(n,n,BufferedImage.TYPE_INT_RGB);g=img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
    void done(String name)throws Exception{
        g.dispose();ImageIO.write(img,"png",dir.resolve(name+".png").toFile());
    }
    void bake()throws Exception{
        start(512);
        // Both mina_poster models map the entire square sprite onto a 10.92 x 14.94 face.
        // Compose in face coordinates so the model restores the portrait, lettering and gems.
        double aspect=10.92/14.94;
        int height=(int)Math.ceil(512/aspect),band=height-86;
        g.scale(1,aspect);
        fade(0,0,512,height,0x07102d,0x097582);
        for(int i=0;i<49;i++){
            int x=(i*73+i*i*3)%512,y=(i*169)%band;
            glow(x,y,22,BLUE);gem(x,y,3+i%5,i%3==0?GOLD:MINT);
        }
        glow(324,205,228,MINT);
        for(int i=0;i<4;i++){int d=10+i*5;g.setColor(World.c(i%2==0?GOLD:INK));g.drawRect(d,d,511-2*d,height-1-2*d);}
        var portrait=Show.Portrait.MINA;
        int width=444;
        int h=(int)Math.round(width*(double)portrait.getHeight()/portrait.getWidth());
        g.drawImage(portrait,(512-width)/2,band-h,width,h,null);
        fade(0,band,512,height-band,0x10263d,0x04071a);
        box(0,band-1,512,4,GOLD);gem(51,band+43,19,MINT);gem(461,band+43,19,MINT);
        text("M I N A    /    鉱 脈 覚 醒",256,band+42,27,GOLD);
        done("poster");
        start(256);fade(0,0,256,256,0x19395a,0x030918);
        glow(126,111,95,MINT);gem(128,83,53,MINT);
        g.scale(1,1.5);text("景品交換所",128,130,39,GOLD);done("prize");
        for(int i=0;i<3;i++){
            start(32);box(0,0,32,32,new int[]{0xf6a334,0x259da8,0x965238}[i]);
            for(int x=0;x<32;x+=2)for(int y=0;y<32;y+=2)veil(x,y,2,2,((x+y)%4==0?INK:WHITE),16);
            for(int x=1;x<32;x+=5){box(x,1,3,1,0xffdb97);box(x,30,3,1,0xffdb97);}
            done("wool"+i);
        }
    }
    public static void main(String[] args)throws Exception{var a=new PrizeAtlas();a.dir=Path.of(args[0]);a.bake();}
}
