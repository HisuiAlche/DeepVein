package vein;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import static java.lang.Math.*;
import static vein.World.c;

class Art {
    static final int W=1152,H=720, INK=0x080e1d,WHITE=0xf6ffff,MINT=0x60ffdc,GOLD=0xffda58,BLUE=0x86d1ff,GRAY=0xa5bbd7,RED=0xff6268;
    static final int[] ORBS={0x788ca5,0x7bd8ff,0x49f68d,0xff454a,0xffc62a,0xf8afff};
    static final int[] JEWEL={0,0xff3448,0x278aff,0xf23a21,0x6839ed,0x0bb680,0x219cfa,0xffa000,0x9440fa,0xe92069};
    Graphics2D g;
    private static final Font systemFont=new Font(Font.DIALOG,Font.BOLD,24);
    static final Font font=loadJapaneseFont();
    private static Font loadJapaneseFont(){
        // Load once on the rendering side. Do not register a global JVM font.
        try(var in=Art.class.getResourceAsStream("/vein/font/DeepVeinJP-Bold.otf")){
            if(in!=null)return Font.createFont(Font.TRUETYPE_FONT,in).deriveFont(24f);
        }catch(java.io.IOException | FontFormatException ignored){}
        for(String family:new String[]{"Noto Sans CJK JP","Yu Gothic","Meiryo","Hiragino Sans"}){
            Font f=new Font(family,Font.BOLD,24);
            if(!f.getFamily().equals(Font.DIALOG)&&f.canDisplayUpTo("鉱脈、覚醒。")==-1)return f;
        }
        return systemFont;
    }
    // Server-configured item names and player names may contain additional glyphs.
    static Font face(String str,int size){
        return (font.canDisplayUpTo(str)<0?font:systemFont).deriveFont((float)size);
    }
    static final String[][] bits={
        {},{"00110","01110","10110","00110","00110","00110","11111"},
        {"11111","11011","00011","11111","11000","11000","11111"},
        {"11111","00011","00011","01111","00011","00011","11111"},
        {"11011","11011","11011","11111","00011","00011","00011"},
        {"11111","11000","11000","11111","00011","00011","11111"},
        {"11111","11000","11000","11111","11011","11011","11111"},
        {"111111","110011","000011","000110","001100","001100","001100"},
        {"11111","11011","11011","11111","11011","11011","11111"},
        {"11111","11011","11011","11111","00011","00011","11111"}
    };
    BufferedImage[] symbols=new BufferedImage[10];
    int blend(int a,int b,double u){
        double v=1-u;
        return ((int)((a>>16&255)*v+(b>>16&255)*u)<<16)|((int)((a>>8&255)*v+(b>>8&255)*u)<<8)|(int)((a&255)*v+(b&255)*u);
    }
    void box(int x,int y,int w,int h,int col){g.setColor(c(col));g.fillRect(x,y,w,h);}
    void veil(int x,int y,int w,int h,int col,int a){g.setColor(new Color((col&0xffffff)|(min(255,max(a,0))<<24),true));g.fillRect(x,y,w,h);}
    void fade(int x,int y,int w,int h,int a,int b){g.setPaint(new GradientPaint(x,y,c(a),x,y+h,c(b)));g.fillRect(x,y,w,h);}
    void poly(int col,int...p){Polygon a=new Polygon();for(int i=0;i<p.length;i+=2)a.addPoint(p[i],p[i+1]);g.setColor(c(col));g.fill(a);}
    void line(int x,int y,int a,int b,int w,int col){g.setStroke(new BasicStroke(w,BasicStroke.CAP_SQUARE,BasicStroke.JOIN_MITER));g.setColor(c(col));g.drawLine(x,y,a,b);}
    void shine(int x,int y,int d,int col){poly(col,x-d,y,x-d/5,y-d/5,x,y-d,x+d/5,y-d/5,x+d,y,x+d/5,y+d/5,x,y+d,x-d/5,y+d/5);}
    void glow(int x,int y,int r,int col){
        if(r<=0)return;g.setPaint(new RadialGradientPaint(x,y,r,new float[]{0,1},new Color[]{new Color(col|0x9a000000,true),new Color(col&0xffffff,true)}));g.fillRect(x-r,y-r,2*r,2*r);
    }
    void text(String str,int x,int y,int sz,int col){label(str,x,y,sz,col,true);}
    void label(String str,int x,int y,int sz,int col,boolean center){
        Font f=face(str,sz);
        g.setFont(f);FontMetrics fm=g.getFontMetrics();if(center)x-=fm.stringWidth(str)/2;
        y+=(fm.getAscent()-fm.getDescent())/2;
        g.setColor(c(INK));g.drawString(str,x,y+max(1,sz/15));
        g.setColor(c(col));g.drawString(str,x,y);
    }
    void splash(String str,int x,int y,int size,int col){
        var f=face(str,size);
        Shape path=f.createGlyphVector(g.getFontRenderContext(),str).getOutline();
        var b=path.getBounds();AffineTransform old=g.getTransform();
        g.translate(x,y);g.scale(min(1,990./max(1,b.width)),1);g.shear(-.13,0);g.translate(-b.getCenterX(),-b.getCenterY());
        stroke(path,size*.21f,INK);stroke(path,size*.125f,col);stroke(path,size*.075f,INK);
        g.setPaint(new GradientPaint(0,b.y,c(WHITE),0,b.y+b.height,c(col)));g.fill(path);g.setTransform(old);
    }
    void stroke(Shape path,float width,int col){
        g.setStroke(new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(c(col));g.draw(path);
    }
    void plate(int x,int y,int w,int h,int edge,int fill){
        box(x+6,y,w-12,h,edge);box(x,y+6,w,h-12,edge);box(x+3,y+3,w-6,h-6,edge);
        box(x+7,y+2,w-14,h-4,fill);box(x+2,y+7,w-4,h-14,fill);box(x+5,y+5,w-10,h-10,fill);
    }
    void gem(int x,int y,int d,int col){
        AffineTransform old=g.getTransform();g.translate(x,y);g.scale(d/20.,d/20.);
        poly(INK,-22,-6,-13,-18,13,-18,22,-6,22,0,0,22,-22,0);
        poly(blend(col,INK,.44),-19,-5,-11,-15,11,-15,19,-5,19,-1,0,18,-19,-1);
        poly(col,-19,-5,-11,-15,11,-15,19,-5,0,10);
        poly(blend(col,WHITE,.49),-19,-5,-11,-15,11,-15,19,-5);
        poly(WHITE,-16,-5,-10,-13,-4,-13,-8,-5);
        poly(blend(col,WHITE,.25),-8,-5,7,-5,0,13);
        poly(blend(col,INK,.18),7,-5,19,-5,0,13);
        g.setTransform(old);
    }
    void tool(int x,int y,double scale,double angle,int col){
        AffineTransform old=g.getTransform();g.translate(x,y);g.rotate(angle);g.scale(scale,scale);
        box(-4,-22,8,42,INK);box(-2,-20,4,38,0xa55029);box(-2,-17,2,33,0xf4ae48);
        box(-13,-20,26,10,INK);box(-17,-17,34,9,INK);box(-20,-12,6,10,INK);box(14,-12,6,10,INK);
        box(-12,-18,24,6,col);box(-16,-15,32,5,col);box(-18,-11,3,7,col);box(15,-11,3,7,col);
        box(-12,-18,24,2,WHITE);box(-4,-19,8,10,0xffb223);box(-3,-19,6,3,0xffea72);
        g.setTransform(old);
    }
    // Original brass prospector robot. Its lamp, eyes and feet move independently.
    void bot(int x,int y,double scale,double t,boolean run){
        AffineTransform old=g.getTransform();g.translate(x,y);g.scale(scale,scale);
        int a=(int)(run?sin(t*18)*3:0);
        for(int k:new int[]{-1,1}){
            box(k*5-4,-8-abs(a)+k*a,9,8,INK);box(k*5-2,-6-abs(a)+k*a,6,4,0x866254);
        }
        g.translate(0,(int)(sin(t*4)*1.2)-abs(a));
        box(-10,-20,20,14,INK);box(-8,-18,16,10,0x1d8e93);box(-6,-15,12,5,0x78fbe3);
        box(-14,-34,28,19,INK);box(-12,-32,24,15,0x914226);box(-9,-31,20,13,0x304055);
        box(-8,-29,18,10,0x0b1426);
        if(t%3.7<3.5){box(-4,-27,3,6,MINT);box(5,-27,3,6,MINT);}
        box(-13,-40,26,10,INK);box(-9,-43,18,10,INK);box(-15,-35,31,5,INK);
        box(-11,-39,22,7,0xff8d18);box(-8,-41,16,5,GOLD);box(-13,-34,27,2,GOLD);
        box(-2,-41,10,10,INK);box(0,-39,6,6,0xfff997);box(1,-38,4,4,WHITE);glow(3,-36,11,GOLD);
        box(-13,-17,6,8,INK);box(-12,-16,4,5,GOLD);box(9,-17,6,8,INK);box(10,-16,4,5,GOLD);
        g.setTransform(old);
    }
    void symbol(int n,int x,int y,double scale,double time){
        if(symbols[n]==null){
            Graphics2D backup=g;
            BufferedImage b=symbols[n]=new BufferedImage(304,340,BufferedImage.TYPE_INT_ARGB);
            g=b.createGraphics();g.translate(152,159);g.shear(-.097,0);
            Area shape=new Area();String[] rows=bits[n];int u=n==7?35:36;
            for(int j=0;j<7;j++)for(int i=0;i<rows[j].length();i++)if(rows[j].charAt(i)=='1')
                shape.add(new Area(new Rectangle(i*u-u*rows[j].length()/2,j*35-123,u,35)));
            int a=JEWEL[n],edge=n==7?0xff5b00:blend(a,INK,.55);
            g.translate(0,13);stroke(shape,41,INK);stroke(shape,32,edge);g.translate(0,-13);
            stroke(shape,39,INK);stroke(shape,30,n==7?0xffea67:0xcdefff);stroke(shape,20,edge);
            stroke(shape,10,n==7?0xffff96:blend(a,WHITE,.37));
            g.setPaint(new LinearGradientPaint(0,-124,0,124,
                new float[]{0,.12f,.39f,.40f,.70f,.90f,1},
                new Color[]{c(WHITE),c(blend(a,WHITE,.49)),c(a),c(blend(a,edge,.46)),c(a),c(blend(a,WHITE,.27)),c(a)}));
            g.fill(shape);g.clip(shape);
            g.translate(0,6);stroke(shape,12,0xfff7d9);g.translate(-6,-12);stroke(shape,12,edge);
            g.translate(6,6);g.shear(-.54,0);veil(-107,-130,26,280,WHITE,70);veil(-70,-130,10,280,WHITE,42);veil(73,-130,41,280,WHITE,36);
            g.dispose();g=backup;
        }
        int a=(int)(152*scale),b=(int)(170*scale);
        g.drawImage(symbols[n],x-a,y-b,2*a,2*b,null);
        if(scale>.6){int z=(int)((14+sin(time*4+n)*11)*scale);
            shine(x+(int)(84*scale),y-(int)(127*scale),z,WHITE);shine(x-(int)(115*scale),y+(int)(90*scale),z/2+3,WHITE);}
    }
}
