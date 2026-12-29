package vein;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static java.lang.Math.*;

final class World {
    static Color c(int i){return new Color(i);}
    Graphics2D g;
    Random rng;
    final int W=384,H=180;
    BufferedImage[] maps=new BufferedImage[7];
    static final int[][] tint={
        {0x1883da,0x71d6ff,0xfff7cb,0x74bec6,0x409bad,0x256979,0x315b47,0x78c93a,0xc4ed59,0x254432},
        {0x5938a4,0xfd7378,0xffd484,0xd56d82,0x904478,0x533b6b,0x4d3044,0xf37f40,0xffcd65,0x351e3d},
        {0x131345,0x214da4,0x66fffe,0x245ba3,0x223687,0x132357,0x241c49,0x3b78c3,0x80f4fb,0x13132e},
        {0x190f31,0x87173b,0xffbb28,0xa8332c,0x762335,0x391731,0x40152a,0xc43825,0xff9b2e,0x1d1026},
        {0x0c1039,0x4e3391,0xf895bd,0x653786,0x412b76,0x271952,0x301b49,0xa0449b,0xff8cce,0x171037},
        {0x116bb7,0x53e7fb,0xfffdce,0x86c6de,0x557fbe,0x3b569a,0x4c3970,0x5ace95,0xe1ff9c,0x1b305e},
        {0x190931,0x8d2bbe,0xffc349,0xba407f,0x772373,0x3a124f,0x461755,0xee7b34,0xffea63,0x270f41}
    };
    int[] t;
    int r(int n){return rng.nextInt(n);}
    void box(int x,int y,int w,int h,int rgb){g.setColor(c(rgb));g.fillRect(x,y,w,h);}
    void grad(int y,int h,int a,int b){g.setPaint(new GradientPaint(0,y,c(a),0,y+h,c(b)));g.fillRect(0,y,W,h);}
    void tree(int x,int y,int k){
        box(x-2*k,y-15*k,4*k,15*k,0x4b2b37);box(x-2*k,y-15*k,k,15*k,0xa46139);
        for(int j=0;j<3;j++){
            int h=y-(14+5*j)*k,w=(11-j*3)*k;
            box(x-w,h,2*w,7*k,t[9]);box(x-w,h,2*w-k,5*k,t[6]);box(x-w,h,w,4*k,t[7]);box(x-w,h,w*2-k,k,t[7]);box(x-w,h,w,k,t[8]);
            for(int i=0;i<12;i++)box(x-w+r(2*w-k),h+r(5*k),k,k,r(2)>0?t[6]:t[7]);
        }
    }
    void land(int x,int y,int w,int h){
        box(x,y,w,h,t[9]);
        for(int b=0;b<h-3;b+=4)for(int a=0;a<w-4;a+=4)
            box(x+a,y+b,4,4,r(3)==0?t[6]:t[9]);
        box(x,y,w,4,t[7]);box(x,y,w,1,t[8]);
        for(int a=0;a<w-4;a+=3){box(x+a,y+2,3,1+r(6),t[7]);if(r(2)==0)box(x+a,y+1,2,2,t[8]);}
    }
    void tower(int x,int y,int h,int w){
        int a=0xe7ca97,b=0x976869;
        box(x-w,y-h,2*w,h,b);box(x-w,y-h,w+2,h,a);
        for(int i=6;i<h-3;i+=10){box(x-3,y-h+i,4,6,0x392952);box(x-2,y-h+i+1,2,4,0xffda6a);}
        for(int i=0;i<w+4;i+=2){box(x-w-3+i,y-h-i*2,2*(w+3-i),4,0x7d2e3e);box(x-w-3+i,y-h-i*2,w+3-i,3,0xde5134);}
        box(x-1,y-h-2*w-11,1,10,0x281e42);box(x,y-h-2*w-11,9,4,0xff4d49);
    }
    void houses(int x,int y,int count){
        for(int i=0;i<count;i++){
            int a=x+i*19,b=y-r(6);
            box(a,b-10,18,10,0x884342);box(a,b-10,13,10,0xf7c479);
            for(int j=0;j<5;j++){box(a-2+j*2,b-11-j*2,22-j*4,2,0x802c39);box(a-2+j*2,b-12-j*2,12-j*2,2,0xff6b32);}
            box(a+3,b-6,4,6,0x622f40);box(a+9,b-7,3,4,0xffff97);
        }
    }
    void crystal(int x,int y,int k,int rgb){
        for(int a=0;a<k;a++){
            int d=k-abs(a-k/2);
            box(x+a,y-3*k-d,k>1?1:2,3*k+d,rgb);if(a<k/2)box(x+a,y-3*k-d,1,d*2,0xf1ffff);
            else box(x+a,y-k-d,1,k+d,t[4]);
        }
    }
    void paint(int s){
        rng=new Random(373+s);t=tint[s];
        grad(0,65,t[0],t[1]);grad(65,55,t[1],t[2]);grad(120,60,t[2],t[4]);
        if(s!=0&&s!=5)for(int i=0;i<136;i++)box(r(W),r(94),1+r(2),1,t[2]);
        if(s!=2&&s!=3){
            int x=s==0?271:96,y=s==0?31:41;
            for(int k=34;k>=14;k-=5){g.setColor(new Color(255,226,145,36));g.fillRect(x-k,y-k,2*k,2*k);}
            box(x-14,y-14,28,28,0xffffd3);
            if(s==4)box(x-18,y-17,23,25,t[0]);
            for(int i=0;i<17;i++){
                int a=r(W),b=19+r(58);
                for(int k=0;k<5;k++){int h=2+r(8);g.setColor(new Color(255,250,238,s==0||s==5?192:65));g.fillRect(a+k*8,b-h,9+r(11),h);}
                box(a-7,b+2,28,1,t[2]);
            }
        }
        for(int layer=0;layer<3;layer++){
            int y=0;
            for(int x=0;x<W;x+=4){
                int h=(int)(79+layer*19+13*sin(.072*x+layer*5)+11*cos(.033*x+layer));
                if(x==0)y=h; y+=Integer.compare(h+r(9)-4,y)*(1+r(4));
                box(x,y,4,158-y,t[3+layer]);
                if(s==0&&y<73)box(x,y,4,4+r(6),0xc6f2f5);
                if(layer==2)box(x,y-r(11),3,13,t[5]);
            }
        }
        if(s==0||s==1||s==5){
            grad(123,42,s==1?0xe57668:0x39beec,t[5]);
            for(int i=0;i<153;i++)box(r(W),124+r(36),2+r(11),1,r(4)>0?t[3]:t[2]);
        }
        if(s==0){
            land(265,119,119,16);houses(271,120,4);tower(305,115,33,7);
            land(0,109,83,30);houses(41,112,2);tower(43,109,44,10);
            for(int i=0;i<7;i++)tree(4+i*5,111+r(7),1);
            for(int i=0;i<5;i++)tree(334+i*11,133+r(8),1+r(2));
            tree(379,136,4);tree(10,132,3);
        }else if(s==1){
            houses(-5,129,5);houses(318,131,5);tower(328,127,42,8);
            for(int x:new int[]{120,262}){box(x,104,2,27,0x381f4b);box(x-10,129,26,4,0x502349);
                for(int j=0;j<7;j++)box(x+2,107+3*j,3+j,3,0xffd9af);}
        }else if(s==2||s==3||s==6){
            for(int x=0;x<W;x+=5){int h=(int)(10+23*pow(cos(x*.05),4))+r(11);
                box(x,0,5,h,t[5]);box(x,0,5,h/2,t[9]);if(r(7)==0)box(x,h-3,2,137-h,t[7]);}
            grad(132,44,t[8],t[4]);for(int i=0;i<90;i++)box(r(W),132+r(32),8,1,t[7]);
            for(int i=0;i<30;i++){int x=r(2)==0?r(87):300+r(87);crystal(x,152,4+r(22),t[8]);}
        }else{
            for(int x:new int[]{22,71,240,329}){
                int y=x==329?78:103;
                for(int i=0;i<6;i++)box(x-23+i*4,y+i*4,46-i*8,5,t[5]);
                land(x-23,y,46,7);tower(x,y,27,6);tower(x+13,y,15,4);tower(x-14,y,13,4);
                box(x-16,y+6,3,48,0x78ccfa);
            }
        }
        for(int x=0;x<W;x+=16){
            int y=147+(int)(6*sin(.055*x))-max(0,31-min(x,W-x))/3;
            land(x,y,16,48);
            if(s==0||s==1||s==5){for(int i=0;i<3;i++){int a=x+r(14);box(a,y-4,1,4,t[7]);if(r(3)==0)box(a-1,y-5,3,2,r(2)==0?0xff5945:0xffff95);}}
        }
        // Timber sleepers and brass rail.
        box(0,156,W,7,0x241a31);
        for(int x=0;x<W;x+=13){box(x,154,8,11,0x744334);box(x,154,7,3,0xd49046);}
        box(0,156,W,2,0xffde84);box(0,160,W,2,0xd8904d);
    }
    void draw(Graphics2D out,int stage,double tm){
        if(maps[stage]==null){
            maps[stage]=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
            g=maps[stage].createGraphics();paint(stage);g.dispose();
        }
        g=(Graphics2D)out.create();g.translate(0,66);g.scale(3,3);g.drawImage(maps[stage],0,0,null);
        if(stage==0){
            g.translate(43,69);g.rotate(tm*.38);
            for(int i=0;i<4;i++){g.rotate(PI/2);box(-1,0,2,26,0x643339);box(1,7,5,19,0xfff6c8);box(1,7,5,2,0xf67937);box(1,22,5,2,0xf67937);}
            box(-3,-3,6,6,0x5d3536);box(-2,-2,4,4,0xffbb3e);
        }
        g.dispose();g=(Graphics2D)out.create();g.translate(0,66);g.scale(3,3);
        for(int i=0;i<48;i++){
            int x=(int)((i*263+tm*4)%384),y=151-(int)((i*31+tm*(6+i%5))%140);
            if(sin(i+tm*3)>.45){box(x,y,1,1,0xfff7ce);if(i%4==0){box(x-1,y,3,1,0xfff9c2);box(x,y-1,1,3,0xfff9c2);}}
        }
        g.dispose();
    }
}
