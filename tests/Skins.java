package vein;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import java.nio.file.*;
public class Skins {
    static String dir="src/main/resources/assets/deepvein/textures/";
    static void png(String name,BufferedImage img)throws Exception{
        File f=new File(dir+name+".png");f.getParentFile().mkdirs();ImageIO.write(img,"png",f);
    }
    public static void main(String[] args)throws Exception{
        Machine m=new Machine(41);m.mount();m.clock=3.4;m.stake=1;m.setting=0;
        var panel=new Cabinet().render(m);
        var front=new BufferedImage(256,256,BufferedImage.TYPE_INT_RGB);
        var g=front.createGraphics();
        g.drawImage(panel.getScaledInstance(256,256,Image.SCALE_AREA_AVERAGING),0,0,null);
        g.setColor(new Color(0x0c172d));g.fillRect(7,227,242,26);
        g.setColor(new Color(0xe9b557));g.drawRect(8,228,240,23);
        g.setColor(new Color(0x69ffde));g.setFont(new Font("Dialog",Font.BOLD,14));
        String caption="D E E P   V E I N    /    空 席";
        g.drawString(caption,(256-g.getFontMetrics().stringWidth(caption))/2,245);g.dispose();
        png("block/panel",front);
        int[] colors={0x192740,0xb67931,0x11b8bb,0x455669,0x610f27};
        String[] names={"steel","brass","lamp","edge","ruby"};
        for(int i=0;i<5;i++){
            var tile=new BufferedImage(16,16,BufferedImage.TYPE_INT_RGB);
            for(int y=0;y<16;y++)for(int x=0;x<16;x++){
                int rgb=colors[i],d=(x*3+y*7)%11;
                int color=x==0||y==0?0xffffff:x==15||y==15?0:rgb;
                double t=color==rgb?0:y==0||x==0?.30:.44;
                int u=0;for(int j=0;j<24;j+=8)u|=Math.min(255,d+(int)((rgb>>j&255)*(1-t)+(color>>j&255)*t))<<j;
                tile.setRGB(x,y,u);
            }png("block/"+names[i],tile);
        }
        for(boolean key:new boolean[]{false,true}){
            var img=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
            g=img.createGraphics();
            if(key)g.rotate(Math.PI/4,16,16);
            int y=key?7:16;
            if(key){
                g.setColor(new Color(0x361426));g.fillRect(13,10,6,23);g.fillRect(18,23,6,6);g.fillRect(18,30,5,4);
                g.setColor(new Color(0xf9b439));g.fillRect(14,11,4,21);g.fillRect(18,24,5,4);g.fillRect(18,31,4,2);
                g.setColor(new Color(0xfff4ac));g.fillRect(14,11,1,21);
            }
            int r=key?9:14;
            for(int c:new int[]{0x471927,0xffdd61,0xc06a15,0x11223b,0x087b89}){
                g.setColor(new Color(c));g.fillOval(16-r,y-r,r*2,r*2);r-=key?1:2;
            }
            g.setColor(new Color(0x6effed));
            g.fillPolygon(new int[]{16,20,16,12},new int[]{y-6,y,y+6,y},4);
            g.setColor(Color.WHITE);g.fillRect(14,y-3,2,3);g.fillRect(key?10:5,y-6,2,3);
            g.dispose();png(key?"item/setting_key":"item/token",img);
        }
    }
}
