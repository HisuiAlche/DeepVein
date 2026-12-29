package vein;
import java.awt.*;
import java.io.*;
import java.awt.image.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

public class ModelArt extends Art {
    File base;
    BufferedImage b;
    void begin(int size,int bg){
        b=new BufferedImage(size,size,BufferedImage.TYPE_INT_RGB);g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        box(0,0,size,size,bg);
    }
    void save(String n)throws Exception{g.dispose();ImageIO.write(b,"png",new File(base,n+".png"));}
    void ring(int x,int y,int d,int col){g.setColor(World.c(col));g.fillOval(x-d,y-d,2*d,2*d);}
    void make()throws Exception{
        var m=new Machine(302);m.mount();m.stage=0;
        var show=new Show();
        for(int i=0;i<5;i++){
            m.digits=new int[][]{{7,7,7},{3,7,5},{5,2,5},{7,7,7},{2,4,6}}[i];
            m.stage=i==4?6:0;
            var screen=show.render(m);
            begin(512,INK);g.drawImage(screen,0,0,512,512,0,67,1152,537,null);
            if(i!=0){
                int color=new int[]{0,BLUE,RED,GOLD,MINT}[i];
                veil(0,0,512,512,INK,114);
                for(int j=0;j<14;j++)shine(10+j*38,40+(j*53)%442,12,color);
                g.scale(1,1.53);splash(new String[]{"","変動中","リーチ！","大当り","RUSH"}[i],256,167,107,color);
            }
            save(i==0?"reels":"status"+i);
        }
        begin(512,INK);
        fade(0,0,512,512,0x17314a,0x151430);
        for(int d=0;d<6;d++)ring(256,256,254-d*5,new int[]{0x141633,0xffbd4d,0x794725,0x35e8dc,0x18283d,0x070f1b}[d]);
        var random=new java.util.Random(36);
        for(int j=0;j<7;j++)for(int i=0;i<92;i++){
            double a=(i+.5*(j%2))*2*PI/92;int r=234-12*j;
            int x=256+(int)(r*sin(a)),y=256+(int)(r*cos(a));
            if(j==0){glow(x,y,10,MINT);ring(x,y,4,i%4==0?GOLD:MINT);}
            else if(random.nextDouble()<.67){ring(x,y,3,0xc5853b);ring(x-1,y-1,2,0xfff7d6);}
        }
        for(int i=0;i<2;i++){
            var tx=g.getTransform();if(i==1){g.translate(512,0);g.scale(-1,1);}
            for(int j=0;j<6;j++){int y=162+j*38,x=43+abs(256-y)/4;
                glow(x,y,32,j%2==0?MINT:BLUE);gem(x,y,14,j%2==0?MINT:BLUE);}
            for(int k=0;k<9;k++){int x=80+16*k,y=363+9*k;ring(x,y,5,GOLD);ring(x-2,y-2,2,WHITE);}
            g.setTransform(tx);
        }
        glow(256,404,77,GOLD);gem(256,413,32,GOLD);text("START",256,414,16,WHITE);
        for(int j=0;j<5;j++)gem(170+43*j,93-6*(2-abs(2-j)),j==2?28:16,j==2?RED:MINT);
        plate(79,128,354,238,0xffbe53,0x481633);plate(84,133,344,228,MINT,INK);
        for(int j=0;j<18;j++)ring(118+16*j,371,4,j%2==0?RED:GOLD);
        save("pinfield");
        begin(256,INK);fade(0,0,256,256,0x15394c,0x090e1d);
        for(int j=0;j<10;j++){line(0,j*14,68,128,3,0x346882);line(255,j*14,188,128,3,0x346882);}
        g.scale(1,2.8);text("鉱 脈 覚 醒",128,46,40,GOLD);save("title");
        begin(128,0x881028);fade(0,0,128,128,0xff5834,0x920637);
        g.scale(1,2.1);text("PUSH",64,30,38,WHITE);save("push");
        begin(256,0x0b1526);for(int i=0;i<6;i++)gem(128,127,112-i*14,new int[]{0xffe190,0xad712a,0x051424,0x18ebe0,0x0f7583,0x54fff5}[i]);
        shine(89,79,33,WHITE);save("emblem");
        String[] names={"onyx","indigo","bronze","gold","chrome","ice","mint","pink","red","shade","lit","opal"};
        int[] colors={0x141827,0x233853,0x986037,0xfcb94b,0xaccadd,0x3996d0,0x28edda,0xff4f97,0xdb213a,0x040916,0xffed94,0xc0fffd};
        for(int k=0;k<names.length;k++){
            begin(32,0);
            for(int y=0;y<32;y++)for(int x=0;x<32;x++){
                int a=colors[k];double q=(x+y*.32)/32%1;
                int tint=blend(a,INK,.07*random.nextDouble()+(y==31?.23:0)+.14*q);
                box(x,y,1,1,blend(tint,WHITE,(y==0?.25:.0)+(q<.25?.13:0)));
            }
            save(names[k]);
        }
    }
    public static void main(String[] args)throws Exception{var a=new ModelArt();a.base=new File(args[0]);a.make();}
}
