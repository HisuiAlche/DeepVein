package vein;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static java.lang.Math.*;
import static vein.Machine.Phase.*;

/** One story beat per paid round, with a separate clock for purely visual accents. */
final class Chapters extends Art {
    static final String[] NAME={"","はじまりの一石","石の歌を聴く","お昼の大事件","迷子の灯り","星祭りの晴れ着","湯気の向こう","星降る秘湯","湯底の星図・前編","湯底の星図・後編","ただいま、星の街","相棒の休日","小さな郵便屋","まぼろしの一粒"};
    static final int[] ORE={0x47d9ff,0x54f1b8,0xffd44d,0xff8042,0xfb6d9f,0xab8aff,0xffef98};
    static final String[][] LINES=new String[14][];
    static {
        String[] story={"","",
          "水晶をそっと叩く。|澄んだ音は、空洞のしるし。|二度鳴ったら？|向こうに水があるんだ。|ピッケが耳を澄ます。|カチッ。少し遅れて、もう一度。|奥に何かある！|でも、この岩は硬すぎる。|割るより、響かせてみよう。|二つ目の石が歌いだした。",
          "お昼にしよう、ピッケ！|ピッケが選んだのは……|それ、青い水晶だよ！|形はそっくりだけどね。|今度はミナがひと口。|がりっ。……あれ？|こっちも水晶！？|ピッケの目が笑ってる。|本物は、ふたつに分けよう。|三角の石も仲間入り。",
          "昔、この坑道で迷ったの。|ランプの油が切れて。|真っ暗で、泣きそうだった。|その時、小さな光がひとつ。|カチッ、カチッ。|私の歩幅で止まってくれた。|出口に着いて振り向いたら、|ランプの主も迷子だった。|だから、一緒に帰ったんだ。|あの灯りは今も隣に。",
          "今夜は鉱山の星祭り！|扇に描いた小さな鉱山。|あの山と、同じ形でしょ？|ひとつ、ふたつ、川に星。|この音、覚えてる？|石が歌った、あのリズム。|橋でピッケが足を揺らす。|扇の上に、金色の大輪！|ねえ、花火はあっちだよ？|五つ目は、祭りの灯。",
          "岩の向こうで水の音。|ピッケ、ここだけ暖かいよ。|六つの石がぴたりとはまる。|真ん中だけが空っぽだ。|岩の隙間から、ふわり。|あっ、ゴーグルが真っ白！|曇ったところに、指先で……|星をひとつ、描いてみた。|あれ？ 岩にも同じ印。|あと一つで、扉が開く。",
          "ここ、二人だけの秘密ね。|天井から星のしずく。|その一粒が波紋を描く。|お湯に浮かぶ小さな灯り。|ピッケも少し休もうね。|手ぬぐい、似合ってるよ。|あの日の足音を思い出す。|ねえ、顔が見えなくなってる！|ゴーグルがまた真っ白。|指で描いた星だけ、残った。",
          "湯気が晴れた、その下に。|底の石に刻まれた七つの点。|ひとつずつ、指で結ぶ。|まるで夜空の星座みたい。|でも、上下が逆さまだ。|ピッケが首をかしげる。|水面に映ったゴーグル。|あの星が、ぴたりと重なる。|星図に細い道が浮かんだ。|続く先は、暗い坑道。",
          "星図を裏返してみよう。|見覚えのある曲がり角。|これは私が迷った道だ。|印は迷子を導く灯り。|星の線は帰り道だった。|あの日、立ち止まった場所。|ピッケが小さな灯りを置く。|今度は私が道しるべになる。|七つの光が一斉に走る。|遠くで町の鐘が鳴った。",
          "七つの石を夜空にかざす。|一軒、また一軒。|消えていた窓に灯りが戻る。|あの日の坑道の向こう側。|ふたりの町が、ここにある。|おかえり、鉱山ガイド。|おかえり、小さな灯り。|探していた宝物は、|一緒に帰れる場所だった。|また、ふたりで。",
          "今日はピッケが案内役。|行き先は、いつもの丘。|お弁当も持ってきた。|今日は四角いおにぎり！|これなら間違えないよね。|ピッケがそっと箱を開く。|中身は、四角い鉱石。|そっちが本物なの？|ミナは笑って腰を下ろした。|二人の休日は長い。",
          "風車の下に小さな手紙。|宛先は、星を灯した二人へ。|差出人の名前がない。|封を開くと、青い石。|そっと叩いて耳を澄ます。|カチッ、カチッ。|向こうに水があるんだ！|地図の端に新しい印。|今度は海の向こうまで。|手紙の返事は、旅のあと。",
          "夜空から、星がひとつ。|誰も見たことのない色。|ピッケがそっと拾い上げる。|小さな声が聞こえた。|……今、しゃべった！？|星の中に、小さな町。|窓の中から誰かが手を振る。|あれ、私たちだ！|二人はそっと手を振り返す。|幻の星は空へ帰った。"};
        for(int i=2;i<story.length;i++){LINES[i]=story[i].split("[|]");if(LINES[i].length!=10)throw new IllegalStateException(NAME[i]);}
    }
    static final class Frames {
        static final BufferedImage SHEET=load();
        static BufferedImage load(){
            try(var in=Chapters.class.getResourceAsStream("/vein/seven.png")){if(in!=null)return ImageIO.read(in);}
            catch(Exception ignored){}
            return null;
        }
    }
    void cg(int i,int x,int y,int w,int h){
        var a=Frames.SHEET;
        if(a==null){box(x,y,w,h,INK);bot(x+w/2,y+h*3/4,5,0,false);return;}
        int u=a.getWidth()/2,v=a.getHeight()/2,l=i%2*u,t=i/2*v;
        int sw=min(u-6,(v-6)*w/h),sh=min(v-6,(u-6)*h/w);
        l+=(u-sw)/2;t+=max(3,(v-sh)/5);
        g.drawImage(a,x,y,x+w,y+h,l,t,l+sw,t+sh,null);
    }
    void fit(String s,int x,int y,int size,int width,int col){
        int px=g.getFontMetrics(face(s,size)).stringWidth(s);
        text(s,x,y,min(size,size*width/max(1,px)),col);
    }
    void mist(int x,int y,int w,int h,double t,double amount){
        var clip=g.getClip();g.clipRect(x,y,w,h);
        for(int k=0;k<24;k++){
            double a=(k*.317+t*.29)%1;
            int r=w/5+(k%4)*w/28,cx=x+(k*119)%w+(int)(w*.09*sin(t*1.7+k)),cy=y+h-(int)(a*h);
            int alpha=(int)(min(1,amount)*146*sin(a*PI));
            g.setPaint(new RadialGradientPaint(cx,cy,r,new float[]{0,1},new Color[]{new Color(233,255,255,alpha),new Color(184,234,255,0)}));
            g.fillOval(cx-r,cy-r,r*2,r*2);
        }
        g.setClip(clip);
    }
    void star(int x,int y,int r,double progress,int color){
        for(int k=0;k<5;k++){
            double a=k*4*PI/5-PI/2,b=a+4*PI/5,p=max(0,min(1,progress*5-k));
            if(p==0)break;
            int l=x+(int)(r*cos(a)),t=y+(int)(r*sin(a));
            line(l,t,l+(int)((x+r*cos(b)-l)*p),t+(int)((y+r*sin(b)-t)*p),max(2,r/12),color);
        }
    }
    void rock(int x,int y,int w,int h,double open){
        var clip=g.getClip();g.clipRect(x,y,w,h);
        int gap=(int)(open*w*.58);
        for(int j=0;j<9;j++){
            int top=y+h*j/9,hh=y+h*(j+1)/9-top;
            int mid=x+w/2+(j%3-1)*w/26;
            for(int s:new int[]{-1,1}){
                int a=s<0?x-gap:mid+gap,b=s<0?mid-gap:x+w+gap;
                box(a,top,b-a,hh,0x172738);
                for(int u=a;u<b-2;u+=w/5){
                    int width=min(b-u-2,w/5-3);
                    box(u+1,top+2,width,hh-4,blend(0x233850,0x53667c,((u-a)/20+j*3)%5*.15));
                    box(u+1,top+2,width,3,0x60748a);
                }
                box(mid+s*gap-3,top,6,hh,0xffdc87);
            }
        }
        g.setClip(clip);
    }
    void gate(Show ui){
        g=ui.g;var m=ui.m;double t=m.age*.001;
        double q=Show.smooth((t-.82)/.91);
        cg(2,34,68,1084,470);rock(0,66,W,475,q);
        if(t<1.52){
            for(int i=0;i<7;i++){
                int k=i-3,x=576+130*k+(int)signum(k)*(int)(q*610),y=288+10*k*k;
                if(k==0)y-=(int)(q*425);
                int c=i==3&&t<.36?0x16243b:ORE[k==0?6:k<0?3+k:6-k];
                if(t>=.36+.12*abs(k)){if(k!=0)c=Color.HSBtoRGB((float)(t*1.5+abs(k)*.19),.72f,1f)&0xffffff;glow(x,y,108,c);shine(x,y,76,WHITE);}
                gem(x,y,i==3?57:37,c);
            }
            if(t<.36)gem(576,100+(int)(188*pow(t/.36,2)),51,GOLD);
        }
        double a=exp(-pow((t-1.48)/.43,2));
        veil(0,66,W,475,0xe2f8ff,(int)(210*a));
        mist(0,66,W,475,t,min(1,a+.08));
        if(t>1.64){
            // Let the steam clear, then tuck the title away for an unobstructed view.
            var saved=g.getComposite();
            double lift=Show.smooth((t-3.13)/.58);
            g.setComposite(AlphaComposite.SrcOver.derive((float)(Show.smooth((t-1.64)/.28)*(1-lift))));
            splash(Lang.get("story.hidden_spring"),585,438-(int)(14*lift),72,GOLD);
            text(Lang.get("story.all_seven_stones"),576,504,24,WHITE);
            g.setComposite(saved);
        }
    }
    void art(Show ui,int e,int rd,double t){
        var clip=g.getClip();g.clipRect(47,86,527,350);
        int frame=switch(e){case 3,11->0;case 5->1;case 7->2;case 10,13->3;default->-1;};
        if(frame>=0)cg(frame,47,86,527,350);
        if(e==2||e==12){
            for(int j=0;j<4;j++){
                int x=130+110*j,y=278+(int)(24*sin(t*2+j));
                glow(x,y,89,ORE[j]);gem(x,y,42,ORE[j]);
                int r=45+(int)((t*53+j*13)%50);g.setColor(new Color(137,243,248,145));g.setStroke(new BasicStroke(2));g.drawOval(x-r,y-r,r*2,r*2);
            }
        }
        if(e==4){
            veil(47,86,527,350,INK,rd<6?169:85);
            int x=172+(int)(96*sin(t*.53));
            poly(0x77673d,x,229,451,338,254,376);glow(x,214,142,GOLD);bot(x,359,3.8,t,true);
            ui.miner(407,408,4.2);glow(406,399,42,MINT);
        }
        if(e==6){
            rock(47,86,527,350,.026);mist(47,86,527,350,t,.19+rd*.045);
            bot(306,414,6.2,t,false);
            if(rd>=6){
                int y=264+(int)(sin(t*4)*7);
                veil(256,y-37,113,64,0xe6faff,187);
                if(rd>=7)star(312,y,30,rd>=8?1:min(1,ui.m.pageTime/1600.),0x44728b);
            }
        }
        if(e==7){
            mist(47,86,527,350,t,.09);
            if(rd>=8){
                double q=rd==8?Show.smooth(ui.m.pageTime/1900.):1;
                g.setColor(new Color(222,251,255,(int)(212*q)));g.fillRoundRect(382,271,106,50,29,29);
                if(rd==10)star(435,295,21,1,0x437594);
            }
        }
        if(e==8||e==9){
            fade(47,86,527,350,0x091932,0x066579);
            for(int k=0;k<16;k++){
                int y=109+k*21,x=75+(int)(67*sin(t+k*3));
                line(x,y,x+410,y,1,0x277388);
            }
            int[] xs={80,170,227,320,378,416,521},ys={289,178,222,182,340,299,193};
            for(int k=0;k<7;k++){
                int y=e==8&&rd<6?510-ys[k]:ys[k];
                if(k>0&&k<=rd)line(xs[k-1],e==8&&rd<6?510-ys[k-1]:ys[k-1],xs[k],y,3,MINT);
                glow(xs[k],y,38,ORE[k]);gem(xs[k],y,13,ORE[k]);
            }
            if(rd>=7||e==9)star(310,265,117,1,GOLD);
            if(e==9)bot(93+rd*40,406,2,t,true);
        }
        if(e==5||e==10||e==13){
            for(int k=0;k<27;k++){
                int x=54+(k*157)%512,y=415-(int)((k*43+t*42)%327);
                shine(x,y,2+(int)(3+3*cos(t*4+k)),k%3==0?MINT:GOLD);
            }
        }
        g.setClip(clip);
    }
    void page(Show ui){
        g=ui.g;Machine m=ui.m;int rd=m.chapter()+1,e=m.journal.episode;
        double t=ui.time;
        int c=ORE[(e-2)%7];
        ui.world.draw(g,switch(e){case 4,6->2;case 5,10->4;case 3,11->0;default->6;},t);
        veil(0,66,W,475,INK,136);plate(43,82,535,358,c,INK);
        art(ui,e,rd,t);
        plate(590,82,519,358,c,0x08172c);
        label(m.chain+Lang.get("story.in_a_row"),615,119,26,c,false);label("ROUND   "+rd+" / 10",746,119,24,WHITE,false);
        text(Lang.get("story.aim_right"),1033,119,24,GOLD);box(610,148,479,2,0x345472);
        fit(Lang.local(NAME[e]),849,200,43,474,c);
        for(int k=0;k<10;k++)box(666+k*37,241,29,5,k<rd?c:0x29425e);
        fit(Lang.local(LINES[e][rd-1]),849,297,30,477,WHITE);
        int n=m.journal.cue(rd);
        if(n>=0){
            String s=Lang.voice(n);
            text(n==58||n==53?Lang.get("story.pikke"):Lang.get("story.mina"),850,352,20,c);
            fit("「"+s+"」",849,391,26,488,GOLD);
        }else{
            for(int k=-2;k<=2;k++)gem(850+k*41,374,11-abs(k)*2,k==0?GOLD:c);
            text(e==5?Lang.get("story.starlight_waltz"):e==10?Lang.get("story.starlight_trail_finale"):Lang.get("story.starlight_trail_field_notes"),850,411,17,GRAY);
        }
        plate(43,452,1066,74,c,0x07162b);
        for(int i=0;i<10;i++){boolean on=i<m.paidCount%10;int x=84+i*46;if(on)glow(x,489,28,c);gem(x,489,17,on?MINT:0x2b445f);}
        text(Lang.get("story.hits")+(m.paidCount%10)+" / 10",630,489,28,WHITE);text(Lang.get("story.paid")+m.bonusPaid+Lang.get("story.balls"),920,489,33,GOLD);
    }
    void ending(Show ui){
        g=ui.g;cg(3,24,66,1104,475);veil(0,66,W,475,INK,86);
        for(int k=0;k<10;k++)shine(133+98*k,134+(int)(16*sin(k+ui.time*6)),13,GOLD);
        splash(Lang.get("story.journey_s_end"),576,255,77,GOLD);text(Lang.get("story.10_wins_home_to_starlight"),576,352,33,WHITE);
        plate(274,410,604,73,GOLD,INK);text(Lang.get("story.1_500_balls_rush_continues"),576,446,28,GOLD);
    }
}
