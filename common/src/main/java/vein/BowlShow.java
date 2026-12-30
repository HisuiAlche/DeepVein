package vein;

import java.awt.*;
import java.awt.geom.*;
import static java.lang.Math.*;
import static vein.Machine.Phase.*;

/** Projection in bowl coordinates. The same renderer is used on the spectator LCD. */
final class BowlShow extends Art{
    static final int CY=344,CX=663,A=356,B=155,ICE=0x69faff;
    static int x(double u){return CX+(int)round(A*u);}
    static int y(double v,double z){return CY+(int)round(B*v-193*z);}
    static int rainbow(double t){return Color.HSBtoRGB((float)(t-floor(t)),.73f,1)&0xffffff;}
    void ellipse(int x,int y,int w,int h,int color){
        g.setColor(new Color(color));g.fillOval(x-w,y-h,w*2,h*2);
    }
    void rail(int x,int y,int w,int h,int weight,int color){
        g.setStroke(new BasicStroke(weight));g.setColor(new Color(color));g.drawOval(x-w,y-h,w*2,h*2);
    }
    void crystal(int x,int y,int r,int color){
        glow(x,y,r*2,color);
        poly(INK,x-r,y-6,x-r/3,y-r,x+r/2,y-r+1,x+r,y,x+r/4,y+r,x-r/2,y+r*2/3);
        poly(color,x-r+3,y-6,x-r/3,y-r+3,x+r/2,y-r+4,x+r-3,y,x,y+r-3);
        poly(blend(color,0x030728,.52),x-r+3,y-6,x,y+r-3,x+r-3,y,x,y+3);
        poly(WHITE,x-r+4,y-6,x-r/3,y-r+3,x,y-4);
        poly(blend(color,WHITE,.72),x,y-4,x+r/2,y-r+4,x+r-4,y);
    }
    void marble(int bx,int by,double size,double t){
        if(size<=0)return;
        int r=max(2,(int)(size*21));
        glow(bx,by,2*r,WHITE);
        g.setPaint(new RadialGradientPaint(bx-r*.28f,by-r*.38f,r*1.4f,
            new float[]{0,.26f,.53f,.78f,1},new Color[]{Color.WHITE,new Color(0xfffdaf),new Color(0xffab1e),new Color(0xa93200),new Color(0xffee87)}));
        g.fillOval(bx-r,by-r,2*r,2*r);rail(bx,by,r,r,2,WHITE);
        shine(bx-r/3,by-r/3,(int)(r*.44),WHITE);
        if(r>10)shine(bx+(int)(cos(t*11)*r),by+(int)(sin(t*11)*r),5,GOLD);
    }
    void basin(Kroon.Ball b,double t,boolean split){
        ellipse(CX,336,396,185,0x030715);
        ellipse(CX,325,391,181,0x97602a);
        for(int j=0;j<48;j++){
            double a=PI*j/24,d=a+PI/24;
            int x1=CX+(int)(cos(a)*389),x2=CX+(int)(cos(d)*389);
            int y1=316+(int)(sin(a)*181),y2=316+(int)(sin(d)*181);
            poly(j%3==0?0x346596:0x173659,x1,y1,x2,y2,(x1+x2)/2,(y1+y2)/2+16);
        }
        ellipse(CX,312,386,179,0x071a38);rail(CX,312,386,179,4,GOLD);
        rail(CX,312,376,172,3,0x68cddd);
        for(int j=0;j<64;j++){
            double a=PI*j/32;int xx=CX+(int)(370*cos(a)),yy=312+(int)(167*sin(a));
            int color=split?rainbow(a/6+t):j%8==0?GOLD:blend(0x19496d,ICE,.5+.5*sin(a*3-6*t));
            ellipse(xx,yy,j%8==0?7:4,j%8==0?5:3,color);
        }
        ellipse(CX,311,A,B,0x07223e);
        for(int i=0;i<40;i++){
            double a=i*PI/20,d=(i+1)*PI/20;
            int col=blend(0x093256,0x178091,.4+.23*sin(6*a+1)+.17*sin(17*a));
            poly(col,CX,CY,x(cos(a)),311+(int)(B*sin(a)),x(cos(d)),311+(int)(B*sin(d)));
        }
        for(int i=10;i>=1;i--){
            double r=i*.1;
            rail(CX,y(0,.17*r*r),(int)(A*r),(int)(B*r),i==10?4:1,i==10?ICE:i==7?0x479aa4:0x216680);
        }
        for(int i=0;i<4;i++){
            int xx=x(Kroon.X[i]),yy=y(Kroon.Y[i],.026);
            boolean v=b.v(i);
            int col=v?GOLD:0x96aabd;
            if(v)glow(xx,yy,78,GOLD);
            ellipse(xx,yy+3,62,31,INK);ellipse(xx,yy,60,28,v?0xe38423:0x597fa4);
            ellipse(xx,yy+3,53,23,0x030c1b);rail(xx,yy,58,26,3,col);
            if(v){rail(xx,yy,63,30,2,0xffed9d);text("V",xx,yy,37,GOLD);}
            else text("×",xx,yy+1,32,GRAY);
        }
        crystal(CX,CY,18,ICE);
    }
    void paint(Show ui){
        Machine m=ui.m;g=ui.g;double t=ui.time,p=m.p();
        m.position();var b=m.orb;boolean success=m.phase==PROMOTE,fail=m.phase==DEFEAT;
        fade(0,66,W,480,0x020d21,0x0b2845);
        for(int i=0;i<58;i++){
            int xx=31+(i*197)%1097,yy=88+(i*113)%428;
            shine(xx,yy,(int)(3+2*sin(t*3+i)),i%5==0?GOLD:0x5487a2);
        }
        for(int i=0;i<9;i++)crystal(49+i*27,503-(i*37)%52,21+i%3*12,i%2==0?0x3768c0:0x268a9e);
        double pop=m.phase==DUEL?Show.smooth(p*1.7):1;
        var tr=g.getTransform();var clip=g.getClip();
        int offset=(int)((1-pop)*290);
        g.translate(0,offset);
        if(success){
            ui.rays(CX,CY,GOLD,t);
            for(int i=0;i<12;i++){
                double a=i*.524+t*.45;
                line(CX,CY,CX+(int)(cos(a)*590),CY+(int)(sin(a)*360),22,rainbow(i*.08+t*.3));
            }
        }
        if(success){
            for(int sign:new int[]{-1,1}){
                int shift=(int)(Show.ease(p*2.7)*sign*390);
                g.translate(shift,0);g.clipRect(sign<0?0:CX,0,sign<0?CX:W,540);
                basin(b,t,true);g.setTransform(tr);g.setClip(clip);
            }
        }else basin(b,t,false);
        g.setTransform(tr);g.setClip(clip);
        if(!success&&!fail){
            int sx=x(-.77),sy=y(-.53,.148)-18;
            if(!m.rolling()){
                for(int q:new int[]{-12,12}){
                    line(89,172+q,sx,sy+q,12,0x0a1733);line(89,172+q,sx,sy+q,5,GOLD);
                }
                double f=m.phase==DUEL?Show.smooth((p-.33)*2.5):1;
                int bx=(int)(128+(sx-128)*f);
                marble(bx,(int)(172+(sy-172)*f),1,t);
                line(sx+20,sy-23,sx+20,sy+20,10,RED);
                bot(76+(int)(55*f),276,2.6,t,f<.98&&f>0);
            }else{
                int bx=x(b.x),by=y(b.y,b.z)-18;
                double scale=Show.sat(1+min(0,b.z)*5);
                if(scale>0)ellipse(bx+3,y(b.y,.17*(b.x*b.x+b.y*b.y)),18,7,0x0c1a2d);
                if(b.speed>1.5){
                    for(int k=1;k<=7;k++){
                        double a=-k*.052;
                        int tx=x(b.x*cos(a)-b.y*sin(a)),ty=y(b.y*cos(a)+b.x*sin(a),b.z)-18;
                        ellipse(tx,ty,10-k,8-k,blend(GOLD,0x176072,k*.12));
                    }
                }
                marble(bx,by,scale,t);
                // Pikke leans after the current ball. No knowledge of the ending.
                var old=g.getTransform();g.rotate(b.x*.26,157,404);
                bot(157,404,3.65,t,false);g.setTransform(old);
                int h=Kroon.nearest(b.x,b.y);
                double d=hypot(b.x-Kroon.X[h],b.y-Kroon.Y[h]);
                if(d<.205&&b.z>=0){
                    rail(x(Kroon.X[h]),y(Kroon.Y[h],.026),71,36,3,WHITE);
                    glow(168,268,64,GOLD);text("！",173,223,48,GOLD);
                }
            }
            if(m.phase!=DUEL||m.age>2560){
                plate(370,75,593,51,GOLD,0x102846);
                text(Lang.get("bowl.v_bowl_land_in_v"),666,100,29,GOLD);
            }
            if(m.phase==CHANCE){
                plate(45,301,216,86,GOLD,0xbf1225);splash("PUSH",156,342,52,WHITE);
                box(48,394,210,9,INK);box(48,394,(int)(210*(1-p)),9,GOLD);
                text(Lang.get("bowl.auto_release_at_zero"),155,424,19,WHITE);
            }else if(m.phase==DUEL)splash(Lang.get("bowl.drop_the_gem"),164,365,34,GOLD);
            else text(Lang.get("bowl.go_for_v"),148,151,32,GOLD);
            return;
        }
        if(success){
            double burst=Show.ease(p*3.1);
            for(int i=0;i<16;i++){
                double a=2*PI*i/16;
                crystal(CX+(int)(burst*390*cos(a)),CY+(int)(burst*165*sin(a)),(int)(18+burst*17),rainbow(i/16.+t*.37));
            }
            glow(CX,CY,276,GOLD);ui.sparks(CX,CY,WHITE,60,2);
            bot(135,425-(int)(45*abs(sin(t*9))),4.3,t,true);
            if(p>.13){
                splash(Lang.get("bowl.v_hit"),CX,180,66,GOLD);splash("＋7R",CX,306,119,WHITE);
                plate(375,403,572,64,GOLD,INK);text(Lang.get("bowl.10_rounds_resume_at_round"),CX,434,35,GOLD);
            }
        }else{
            int h=Kroon.nearest(b.x,b.y);
            rail(x(Kroon.X[h]),y(Kroon.Y[h],.026),68,34,5,WHITE);
            veil(0,66,W,474,INK,96);
            bot(143,417,3.6,t,false);
            splash(Lang.get("bowl.missed_v"),CX,221,65,GRAY);
            plate(303,380,720,80,m.big?GOLD:BLUE,INK);
            text(m.big?Lang.get("bowl.450_balls_rush_starts"):Lang.get("bowl.450_balls_back_to_base"),CX,420,36,m.big?GOLD:WHITE);
        }
    }
}
