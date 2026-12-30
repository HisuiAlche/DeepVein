package vein;

import java.awt.*;
import static java.lang.Math.*;
import static vein.Custom.*;

/** The right panel leaves the playfield and the fire / PUSH controls available. */
final class CustomPanel extends Art {
    static final int X=1246;
    static final int[] TINT={0xff5963,MINT,GOLD,0xffacce,0xc2a0ff,BLUE};
    void click(Machine m,int x,int y){
        Custom c=m.custom;
        if(x>1550&&y<106||y>=944&&x>=1465){c.open=false;return;}
        if(y>=944&&x>=1260&&x<1453){c.change(m,6);return;}
        for(int i=0;i<6;i++){
            int top=134+116*i;
            if(x>=1260&&x<1650&&y>=top&&y<top+106){
                if(x>=1568&&m.remote==null){m.customDemo(i);return;}
                c.change(m,i);return;
            }
        }
    }
    void render(Dashboard d,Machine m){
        g=d.g;
        var c=m.custom;boolean demo=m.remote==null;
        plate(X,15,420,1050,0x378783,0x081727);
        fade(X+5,21,410,106,0x194456,0x0a1829);
        gem(1292,64,23,MINT);
        label(Lang.get("cues.cue_settings"),1329,62,31,WHITE,false);
        label(Lang.get("cues.personal_applies_from_the_next"),1273,107,19,MINT,false);
        d.button(1569,37,73,52,"×",GRAY);
        for(int i=0;i<6;i++){
            int y=134+i*116,col=TINT[i];boolean on=c.on(1<<i),over=d.over(1260,y,390,106);
            int edge=over?WHITE:on?col:0x34516d;
            plate(1260,y,390,106,edge,on?blend(0x0a1829,col,.135):0x122237);
            box(1263,y+2,5,102,on?col:0x294258);
            int x=1280;
            label(""+(i+1),x,y+30,18,on?col:GRAY,false);
            label(Lang.local(NAME[i]),x+24,y+29,i==1||i==4?21:24,WHITE,false);
            int sx=demo?1468:1545;
            plate(sx,y+10,88,39,on?col:0x37516e,on?blend(col,INK,.71):0x0b1626);
            text(!on?"OFF":i!=2?"ON":c.on(BELL)?Lang.get("cues.sound_on"):Lang.get("cues.light_only"),sx+44,y+29,19,on?col:GRAY);
            if(demo){
                plate(1568,y+8,71,44,0x5385a4,d.over(1568,y,82,106)?0x416982:0x1d384f);
                text(Lang.get("cues.demo"),1603,y+30,19,BLUE);
            }
            label(Lang.local(TIP[i]),x,y+75,20,on?WHITE:GRAY,false);
        }
        label(demo?Lang.get("cues.demo_no_records_or_payout"):Lang.get("cues.odds_and_cost_stay_the"),1270,865,21,GOLD,false);
        label(c.failed?Lang.get("cues.save_failed_session_only"):Lang.get("cues.1_6_toggle_0_all"),1270,907,20,c.failed?RED:GRAY,false);
        d.button(1262,948,187,79,Lang.get("cues.all_off"),GRAY);
        d.button(1465,948,183,79,Lang.get("cues.close"),MINT);
    }
    static void star(Art a,int x,int y,boolean lit,double time){
        a.poly(INK,x-23,y,x,y-23,x+23,y,x,y+23);
        a.poly(0xc39d52,x-20,y,x,y-20,x+20,y,x,y+20);
        a.poly(0x132138,x-17,y,x,y-17,x+17,y,x,y+17);
        if(lit){
            a.glow(x,y,51,GOLD);a.shine(x,y,20+(int)(3*sin(time*7)),GOLD);a.shine(x,y,12,WHITE);
        }else a.shine(x,y,12,0x485168);
    }
    static void effect(Show a,Machine m){
        var c=m.custom;
        if(c.pulse>0){
            double p=1-c.pulse/1120.;
            int red=0xff2844;
            for(int j=0;j<2;j++){
                double v=p*1.46-j*.32;
                if(v<0||v>1)continue;
                int y=506-(int)(390*Show.ease(v));
                for(int x:new int[]{54,1098}){
                    a.glow(x,y,111,red);a.gem(x,y,19,red);a.shine(x,y,29,WHITE);
                }
            }
            if(!m.pushable()&&m.mina.line<14&&!m.paying()&&p<.90){
                a.plate(419,456,314,58,red,0x5c0b22);
                a.gem(451,484,19,red);a.text(Lang.get("cues.red_vein_early_flash"),594,483,28,WHITE);
            }
        }
        if(c.whisper||c.prism){
            var g=a.g;Shape clip=g.getClip();
            int h=c.whisper?224:154,mid=c.whisper?346:309;
            double f=min(Show.ease(m.age/155.),Show.smooth((m.span-m.age)/155.));
            int half=(int)(h*f*.5);
            if(half<2)return;
            int tint=c.whisper?0xffafd4:GOLD;
            g.clipRect(0,mid-half,W,2*half);
            a.fade(0,mid-h/2,W,h,0x321638,0x06172a);
            for(int i=0;i<35;i++){
                int x=(int)((i*143+m.age*.23)%1210);
                int col=c.whisper?tint:Color.HSBtoRGB((float)(i*.118+m.clock*.3),.72f,1f);
                a.line(x,mid-110,x-118,mid+115,4+i%5,a.blend(INK,col,.42));
                if(i%3==0)a.shine(x,mid+((i*53)%110)-55,i%9+7,col);
            }
            if(c.whisper){
                int x=6-(int)(62*(1-f));
                a.glow(273,mid,173,tint);
                g.drawImage(Show.Portrait.MINA,x,mid-191,607,809,null);
                a.label(Lang.get("cues.mina_our_secret"),615,mid-55,24,tint,false);
                a.text(Lang.get("cues.did_we_win"),805,mid+18,49,WHITE);
                a.gem(1029,mid-56,15,tint);
            }else{
                for(int i=0;i<7;i++){
                    double u=Show.sat((m.age-i*46)/220.);
                    int x=174+i*133,y=mid-(int)(32*sin(i*.85));
                    int col=Color.HSBtoRGB(i/7f,.73f,1);
                    if(u>0){a.glow(x,y,77,col);a.gem(x,y,(int)(46*u),col);a.shine(x-12,y-12,13,WHITE);}
                }
                a.splash(Lang.get("cues.rainbow_vein"),576,mid,62,GOLD);
            }
            g.setClip(clip);
            a.box(0,mid-half,W,3,tint);a.box(0,mid+half-3,W,3,tint);
        }
    }
}
