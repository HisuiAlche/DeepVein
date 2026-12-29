package vein;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import static java.lang.Math.*;
import static vein.Machine.*;
import static vein.Machine.Phase.*;

final class Show extends Art {
    final BowlShow bowlShow=new BowlShow();
    final Chapters chapters=new Chapters();
    final World world=new World();
    final BufferedImage lcd=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
    Machine root,m; Ticket t;
    double time,p;
    private final BufferedImage prior=new BufferedImage(W,474,BufferedImage.TYPE_INT_RGB);
    // The previous clean picture is kept only while a caption is on top.
    private final BufferedImage clean=new BufferedImage(W,474,BufferedImage.TYPE_INT_RGB);
    private boolean overlay;
    private int lastSeq=-1;
    private Machine previous;
    private double elapsed,previousTime;
    private int blendMs;
    static double sat(double x){return max(0,min(1,x));}
    static double smooth(double x){x=sat(x);return x*x*(3-2*x);}
    static double ease(double x){return 1-pow(1-sat(x),3);}
    int mix(int a,int b,double s){return a+(int)round((b-a)*s);}
    // Hold the outgoing frame as a short dissolve. The HUD and touch targets stay live.
    void edge(){
        boolean swapped=m!=previous;
        if(swapped||m.seq!=lastSeq){
            blendMs=previous==null?0:swapped?260:switch(m.phase){
                case TITLE,RETURN,ENTER,EXIT,BRANCH,ANNOUNCE,AIM,DUEL,DEFEAT->355;
                case BLACKOUT->1;
                case STRIKE->55;case WIN->m.compare?75:0;
                case ACTION,PRE,ROUND,BONUS,REPEAT,CUT,PUSH->200;
                case DECIDE,CHANCE,SWING,PROMOTE->130;
                case SPIN->120;
                case SETTLE->t.route()>=0?280:0;
                default->0;};
            if(blendMs>0){var q=prior.createGraphics();q.drawImage(overlay?clean:lcd,0,overlay?0:-66,null);q.dispose();}
            previous=m;lastSeq=m.seq;elapsed=0;
        }else elapsed+=max(0,m.clock-previousTime)*1000;
        previousTime=m.clock;
    }
    void dissolve(){
        if(elapsed>=blendMs)return;
        Composite before=g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive((float)(1-smooth(elapsed/blendMs))));
        g.drawImage(prior,0,66,null);g.setComposite(before);
    }
    int mx=-1,my=-1;
    static final int[] BX={22,231,405,585,722,835}, BW={197,162,168,125,101,295};
    static final int[] KEYS={'D','S','A','X','L',32};
    static final String[] EXTRAS={"ノーマルリーチ","SP ハズレ","復活大当り","虹保留・プレミア","一閃・星斬り","７図柄へ昇格","閃光の一撃","最終防衛線・敗北","最終防衛線・逆転"};
    boolean inside(int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    int item(int menu){
        for(int i=0;i<(menu==1?21:9);i++)if(inside(99+322*(i%3),149+(menu==1?60:70)*(i/3),310,menu==1?53:60))return i;
        return -1;
    }
    void click(Machine a,int x,int y){
        mx=x;my=y;
        if(a.menu==3){a.album.click(a,x,y);return;}
        if(a.menu==1&&inside(111,78,170,65)){a.album.open(a);return;}
        if(a.menu==1&&a.galleryMode==0&&inside(99,632,954,45)){a.showcase(x<418?24:x<740?25:26);return;}
        if(a.menu==1&&inside(284,78,672,62)){
            a.galleryMode=(x-284)/168;a.selection=0;return;
        }
        if(a.menu==1&&a.galleryMode==3){
            int j=item(1);
            if(j>=0&&j<9)a.choose(j);
            else if(inside(958,78,103,65))a.open(0);
            return;
        }
        if(a.menu==1&&a.galleryMode==0&&inside(99,576,954,55)){a.showcase(x<418?21:x<740?22:23);return;}
        if(a.menu==2&&a.freePlay&&inside(106,447,938,64)){
            if(x>=705)a.testLine();
            else if(x>=267)a.practiceSetting(1+(x-267)/70);
            return;
        }
        if(a.menu==2&&inside(105,376,942,61)){a.command('L');return;}
        if(a.menu>0){
            int i=item(a.menu);if(i>=0&&!(a.menu==1&&a.galleryMode!=0&&i>=15))a.choose(i);else if(inside(959,79,99,68)||y>639)a.open(0);
            return;
        }
        if(y>610){for(int i=0;i<6;i++)if(inside(BX[i],622,BW[i],75))a.command(KEYS[i]);}
        else if(inside(0,66,W,535))a.command(32);
    }
    BufferedImage render(Machine a){
        root=a;m=a.active();time=m.clock;t=m.run;p=m.p();
        edge();overlay=false;g=lcd.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);
        box(0,0,W,H,INK);
        if(m.phase==BLACKOUT){
            blackout();if(root.menu>0)menu();g.dispose();return lcd;
        }
        g.setClip(0,66,W,540);
        world.draw(g,m.stage,time);
        if(m.phase==IDLE||m.phase==SPIN||m.phase==SHIFT||m.phase==PRE||m.phase==MISS||m.phase==SETTLE||m.phase==RETURN||m.phase==REACH){
            miner(90,530,3.25);
            tool(136,484,1.74,.55+.12*sin(time*3),MINT);
            chest(1054,526,2.8,false);
        }
        scene();
        if(m.flash>0){
            int d=10+m.flash/30;
            for(int x:new int[]{0,W-d})box(x,66,d,540,GOLD);
            veil(0,66,W,540,GOLD,m.flash/7);
        }
        dissolve();
        if(m.mina.line>=14||m.mina.reveal==Mina.ECHO){
            var layer=clean.createGraphics();layer.drawImage(lcd,0,-66,null);layer.dispose();overlay=true;
        }
        transmission();CustomPanel.effect(this,m);g.setClip(null);hud();
        if(m.custom.lit)CustomPanel.star(this,1101,109,true,time);
        buttons();if(root.menu>0)menu();
        g.dispose();return lcd;
    }
    void transmission(){
        var v=m.mina;
        if(v.reveal==Mina.ECHO&&(m.phase==REACH||m.phase==PAUSE||m.phase==BRANCH||m.phase==TITLE)){
            double scan=m.phase==REACH?smooth(p):m.phase==PAUSE?1:0;
            if(m.phase==REACH||m.phase==PAUSE){
                int y=490-(int)(76*scan);
                int x=165+(int)(804*scan);
                bot(96,478,2.7,time,true);
                var old=g.getComposite();
                g.setComposite(AlphaComposite.SrcOver.derive(.24f));
                poly(MINT,104,381,x,y-77,x,y+46);
                g.setComposite(old);
                for(int k=0;k<12;k++){
                    int a=176+k*72,b=436+(int)(12*sin(k*1.7));
                    if(a<x){line(a-49,b-12,a,b,4,0x4acdc8);gem(a,b,9,MINT);}
                }
                glow(x,y,88,MINT);
                if(scan>.86){
                    gem(969,417,29,GOLD);shine(963,405,14,WHITE);
                    if(m.phase==PAUSE){
                        for(int k=0;k<2;k++){
                            double ring=(m.age-100-230*k)/490.;
                            if(ring>0&&ring<1){
                                int radius=28+(int)(94*ring);
                                var paint=g.getComposite();
                                g.setComposite(AlphaComposite.SrcOver.derive((float)(1-ring)));
                                g.setStroke(new BasicStroke(5));g.setColor(World.c(k==0?MINT:GOLD));
                                g.drawOval(969-radius,417-radius,radius*2,radius*2);g.setComposite(paint);
                            }
                        }
                    }
                }
            }else{
                // The signal returns along the seam, one ore at a time.
                double q=m.phase==BRANCH?p:1;
                for(int k=0;k<13;k++){
                    int x=984-68*k,y=182+(int)(35*sin(k*.76));
                    if(k/13.<=q){glow(x,y,46,GOLD);gem(x,y,16,MINT);}
                }
                if(m.phase==TITLE)bot(119,468,3.1,time,false);
            }
        }
        int i=v.line;
        if(m.custom.whisper||i<14||m.phase==BLACKOUT||m.phase==WIN||m.phase==STRIKE||m.phase==ANNOUNCE||m.phase==AIM||m.collecting())return;
        boolean robot=i==53,rare=i>=50,hot=i>=21&&i<=23;
        int c=rare?GOLD:hot?0xff7151:i>=18&&i<=20?GOLD:MINT;
        if(robot){bot(152,403,4.1,time,true);glow(161,258,94,GOLD);}
        if(hot||robot){
            for(int k=0;k<17;k++)gem(64+64*k,87+(int)(6*sin(k*.5+time*8)),8,k%2==0?c:WHITE);
        }
        if(i>=14&&i<=17&&m.phase==REACH)return;
        String words=Mina.SUB[i];
        int y=switch(m.phase){
            case PUSH,CHANCE,DUEL,SWING,PROMOTE,REVIVE,ENTER->m.bowlScene()?106:136;
            case ACTION,CUT->435;
            case TITLE->465;
            case SPIN->i>=14&&i<=17?132:491;
            default->494;
        };
        int w=211+words.length()*31,x=(W-w)/2;
        plate(x,y-30,w,60,c,0x081527);
        plate(x+9,y-22,93,44,c,blend(INK,c,.23));
        text(robot?"ピッケ":"ミナ",x+55,y,22,c);
        for(int k=0;k<4;k++){
            int h=5+(int)(11*abs(sin(time*14+k*1.26)));
            box(x+118+k*8,y-h,5,h*2,c);
        }
        label(words,x+165,y,29,WHITE,false);
    }
    void hud(){
        fade(0,0,W,65,0x233958,0x0d1a30);
        box(0,63,W,3,0x42708c);box(0,66,W,3,INK);
        tool(35,35,1.06,.78,MINT);tool(36,35,1.06,-.78,GOLD);
        label("鉱脈覚醒",72,29,30,GOLD,false);label("D E E P   V E I N",76,52,11,MINT,false);
        box(231,12,2,42,0x46647e);
        int a=m.high()||m.stage==6?GOLD:MINT;
        if((m.phase==SPIN||m.phase==REPEAT)&&!t.rush())a=tierColor(1+m.repeat,.3);
        String mode=m.demo?"試 演":m.high()?"ST "+m.left:"通 常";
        plate(255,13,87,38,a,0x122637);text(mode,298,31,19,a);
        int location=m.busy()&&t.route()>=0&&m.phase.ordinal()>=TITLE.ordinal()&&m.phase.ordinal()<=DECIDE.ordinal()?MAP[t.route()]:m.stage;
        if(m.collecting()&&m.page()==9)location=6;
        if(m.collecting()&&m.page()>=1&&m.page()<=7)location=m.page()-1;
        label(STAGES[location],361,30,23,WHITE,false);
        if(m.chain>0){
            box(351,2,280,58,INK);
            text(m.chain+"連",392,32,23,GOLD);
            for(int i=0;i<7;i++){
                int k=new int[]{0,1,2,6,5,4,3}[i],x=444+i*28;
                boolean lit=Journal.lit(m)>k;
                if(!lit&&k==6&&m.chain==6)glow(x,32,13+(int)(9*sin(time*5)),GOLD);
                gem(x,32,12,lit?Chapters.ORE[k]:0x374056);
            }
        }else for(int i=0;i<7;i++)box(530+13*i,29,9,9,i==location?a:0x49617a);
        String[] score={root.gapText(),""+root.wins,""+root.balls};String[] names={"回転","大当り","総払出"};
        for(int i=0;i<3;i++){
            int x=654+144*i;box(x-15,14,2,38,0x46647e);label(names[i],x,32,16,GRAY,false);
            int sz=23;
            while(sz>11&&g.getFontMetrics(face(score[i],sz)).stringWidth(score[i])>(i==0?77:66))sz--;
            label(score[i],x+(i>0?61:48),31,sz,i==2?GOLD:i==0?MINT:WHITE,false);
        }
        // Angled chrome rails frame the display.
        for(int i=0;i<2;i++){
            AffineTransform old=g.getTransform();if(i==1){g.translate(W,0);g.scale(-1,1);}
            poly(INK,0,65,71,65,23,113,23,499,62,543,0,543);
            poly(0x42607d,0,67,63,67,16,114,16,498,53,543,0,543);
            poly(0xa4cde4,0,68,55,68,10,113,0,113);
            for(int j=0;j<18;j++)box(4,122+21*j,8,14,(j+(int)(time*5))%6==0?WHITE:blend(a,INK,.27));
            g.setTransform(old);
        }
        veil(0,540,W,66,INK,237);box(0,540,W,3,0x496081);
        label("保留",27,573,20,GRAY,false);
        for(int i=0;i<4;i++){plate(84+i*56,553,48,41,0x374b64,0x091525);}
        Machine holds=m.custom.sample>=0?m:root;
        int j=0;for(Ticket q:holds.stock){
            int level=holds.visible(q,j);
            int x=108+j++*56,o=level==5?Color.HSBtoRGB((float)time%1,.7f,1f):ORBS[level];
            if(level>=3)glow(x,574,31,o);gem(x,574,17,o);
        }
        if(!holds.parked.isEmpty()){text("通常保留 "+holds.parked.size(),217,527,15,GOLD);}
        box(319,556,2,35,0x334b65);
        String line=m.demo?"演出試演中   /   Esc で本編に復帰":m.busy()?switch(m.phase){
            case PRE->m.custom.quiet?"変動中":CUES[t.cue()];case SHIFT->"ステージチェンジ";case SPIN->m.repeat>0?"再始動 ×"+(1+m.repeat):"変動中";
            case REPEAT->"疑似連続予告";case REACH->"リーチ！";case BRANCH->"役物作動！";case REVIVE->"復活！";
            case WIN->"大当り！  ラウンド判定中";case MISS->t.revive()?"図柄停止  •  …？":m.last;
            case BONUS,ENTER,EXIT->m.last;default->t.route()<0?"変動中":QUEST[t.route()];}:m.last;
        if(m.busy()&&t!=null){
            if((m.phase==SPIN||m.phase==REPEAT)&&!t.rush())line=m.repeat==3?"虹の疑似連 ×4   /   大当り確定！":m.repeat==0?"変動中":"再始動  ×"+(1+m.repeat);
            if(m.phase==DECIDE)line=p<.4?"勝負の一撃！":m.failed()?FAIL[t.route()]:SUCCESS[t.route()];
            if(m.phase==SETTLE)line=t.route()==-2?"中央図柄が停止します":"中央図柄が減速中";
            if(m.phase==MISS)line=t.revive()?"中央図柄に異変…":(t.route()>=0?FAIL[t.route()]+"   /   ":"")+"ハズレ";
            if(m.phase==RETURN)line=m.demo?"試演終了   /   本編に戻ります":m.last;
            if(m.phase==WIN)line="大当り！  "+t.digit()+" 図柄揃い";
            if(m.phase==REVIVE)line="再始動！  中央の図柄に注目";
            if(m.phase==ACTION)line=QUEST[t.route()];
            if(m.phase==PUSH)line=m.pressed?"ボタン作動！":"ボタンで決着！";
            if(m.phase==CUT)line=TITLES[t.route()]+"   /   カットイン";
            if(m.phase==REACH)line="左右が "+t.digit()+" で揃った！   中央に注目";
            if(m.phase==EXIT)line="星脈RUSH 終了   /   通常モードへ";
            if(m.phase==ENTER)line="星脈RUSH   /   ST 12回";
        }
        if(m.alert>0&&!m.demo)line="保留変化！  次の鉱石に注目";

        if(m.phase==PAUSE)line="…";
        if(m.phase==STRIKE)line="鉱脈覚醒";
        if(m.phase==ANNOUNCE)line=CALL[m.grade()]+"！";
        if(m.phase==AIM)line="自動右打ち   /   ハンドル操作は不要です";
        if(m.contest())line=switch(m.phase){
            case PROMOTE->"10R昇格！  4Rから自動で再開します";
            case DEFEAT->m.big?"3R終了  /  星脈RUSHへ":"3R終了  /  通常へ";
            case CHANCE->"PUSHで決着！";
            default->"3R終了  /  10R昇格チャレンジ";};
        if(m.bowlScene())line=switch(m.phase){
            case DUEL->"3R終了   ／   原石がVに入れば＋7R";
            case CHANCE->"PUSHで放出   ／   時間切れで自動放出";
            case IMPACT->"450玉 獲得済み   ／   金のVを狙え！";
            default->line;};
        if(m.chain==6&&m.high()&&!m.paying()&&(m.phase==SPIN||m.phase==IDLE))line="あと１石   ／   湯気の向こうへ";
        if(m.phase==ROUND)line="右打ち中   /   右の大入賞口で ＋15 玉";
        if(m.phase==BONUS)line="払出完了   ＋"+m.bonusPaid+" 玉";
        if(m.phase==WIN&&m.earlySeven()&&m.age>=2150)line="７図柄へ昇格！";
        if(m.phase==IDLE&&root.board!=null&&root.spins==0)line="クリックで発射・停止   /   中央を狙おう";
        if(root.stake>0&&!m.demo&&m.phase==BONUS)line="今回の払出   ＋"+m.bonusPaid+" 玉";
        if(root.stake>0&&m.phase==IDLE&&root.setting!=0&&!root.funded())line=root.exactOnly?"指定額面のチップが不足しています":"残高不足   /   通貨を補充してください";
        if(m.custom.sample>=0&&!m.paying())line=Custom.NAME[m.custom.sample]+"   ／   "+Custom.POINT[m.custom.sample];
        label(line,344,572,18,m.demo?GOLD:WHITE,false);
        if(m.demo)text("試演中  /  Esc で戻る",1007,572,16,GOLD);else if(m.high())text(m.chain+" 連   残り "+m.left+" 回",1008,572,22,GOLD);
        else if(m.busy()&&t!=null&&t.route()>=0&&m.phase.ordinal()>=TITLE.ordinal()&&m.phase.ordinal()<=DECIDE.ordinal())
            text("★".repeat(RANK[t.route()])+"☆".repeat(5-RANK[t.route()]),1019,572,24,GOLD);
        else if(!m.demo)text(root.custom.on(Custom.WARN)?"先バレ ON":"●  "+(root.auto?"AUTO":"MANUAL"),1026,572,16,MINT);
    }
    void buttons(){
        fade(0,606,W,114,0x243752,0x0c1321);box(0,605,W,3,0x58718e);
        String main=m.collecting()?"右打ち中":m.pushable()?"PUSH !":m.demo?"試演中":root.board!=null?(root.auto?"停 止":"発 射"):m.busy()?root.stock.size()>=root.capacity()?"入賞待機":"保留追加":"発 射";
        String[] names={"演出図鑑","台設定",m.demo?"試演終了":root.auto?"発射中":"停止中","× "+SPEEDS[m.speed],Sfx.broken?"音声 ×":root.audio.muted?"消音中":"音量",main};
        String[] hints={"D","S",m.demo?"Esc":"A","X","L","SPACE"};
        if(root.remote!=null||root.setting==0){
            names[0]=root.setting==0?(root.spins==0&&!root.playing()?"空 席":"遊技中"):root.multi?"×"+root.stake+"  "+root.balance/root.stake+"回":"所持 "+root.balance+" 枚";hints[0]="TOKEN";
            names[1]=root.multi?"×"+root.stake+" 1枚":"掛金 "+root.stake+" 枚";hints[1]="1 回転";
            names[3]=root.setting==0?"観戦":m.sealed()?"閉鎖中":root.heldBalls>=root.unit?"持ち玉":root.funded()?"トークン":"不足";hints[3]="次の入賞";
            if(!root.funded()&&root.setting!=0&&!m.busy())names[5]="残高不足";
        }
        for(int i=0;i<6;i++){
            int x=BX[i],w=BW[i];boolean hover=inside(x,622,w,75)&&root.menu==0;
            int col=i==5?(m.pushable()?0xff4a35:0xffaa28):i==2&&root.auto?0x138675:0x304967;
            if((root.remote!=null||root.setting==0)&&(i==0||i==1||i==3))col=i==0?0x0c5957:0x152c43;else if(hover)col=blend(col,WHITE,.20);
            plate(x,628,w,72,INK,blend(col,INK,.45));plate(x,621,w,70,blend(col,WHITE,.43),col);
            box(x+8,624,w-16,3,i==5?0xffee9f:blend(col,WHITE,.28));
            if(i==5&&m.paying()&&!m.pushable()){text(m.collecting()?"右打ち  AUTO":m.phase==AIM?"自動で右打ち":m.contest()?"昇格判定":"大当り",x+w/2,655,28,WHITE);}
            else if(i==5){
                int mid=x+w/2-35;g.setFont(face(names[i],28));g.setColor(World.c(0x33190b));
                g.drawString(names[i],mid-g.getFontMetrics().stringWidth(names[i])/2,666);
                plate(x+w-85,641,69,30,0xfcd264,0x703918);text("クリック",x+w-51,655,15,WHITE);
            }else{
                text(names[i],x+w/2,648,i<2&&root.multi?Math.min(20,210/Math.max(1,names[i].length())):i==4?18:21,WHITE);text(hints[i],x+w/2,675,13,0xc6def5);
            }
        }
    }
    void menu(){
        if(root.menu==3){root.album.render(this);return;}
        veil(0,0,W,H,INK,191);plate(69,67,1014,620,0x558ba9,0x101f35);
        boolean d=root.menu==1;
        if(d){plate(99,84,174,48,MINT,0x154153);text("星祭り・図鑑 G",186,107,19,MINT);}else label("台設定",102,110,30,GOLD,false);
        if(d){
            for(int i=0;i<4;i++){
                int x=284+i*168;boolean on=root.galleryMode==i;
                plate(x,84,160,48,on?GOLD:0x446488,on?0x694518:0x1c304b);
                text(new String[]{"通常試演","成功を見る","失敗を見る","声と違和感  N"}[i],x+80,107,19,on?GOLD:WHITE);
            }
        }else label("通常時の待機中に背景を変更できます",285,111,18,WHITE,false);
        text("×",1016,107,36,GRAY);
        int hover=item(root.menu);
        if(d&&root.galleryMode==3){
            for(int i=0;i<Mina.DEMOS.length;i++){
                int x=99+322*(i%3),y=149+60*(i/3);
                boolean on=(hover<0||hover>=9?root.selection:hover)==i;
                int col=i==0?BLUE:i==1?MINT:i==7?GOLD:i==8?RED:0xffb565;
                plate(x,y,310,53,on?WHITE:blend(col,INK,.47),on?0x35536e:0x192940);
                plate(x+10,y+8,39,37,col,0x0a1523);text(""+(i+1),x+29,y+26,22,col);
                label(Mina.DEMOS[i],x+60,y+26,20,WHITE,false);
            }
            plate(99,354,954,251,0x37607a,0x09182b);
            bot(233,558,3.9,time,false);
            glow(245,417,70,MINT);
            for(int k=0;k<3;k++)gem(158+74*k,572,14,k==(int)(time*3)%3?GOLD:MINT);
            label("聴き比べ　／　返事のない坑道",366,410,32,MINT,false);
            label("まず 1 で、右の図柄が止まる瞬間を覚えよう。",366,469,23,WHITE,false);
            label("次は 2 。ピッケのランプが照らした先に注目！",366,509,23,WHITE,false);
            label("2 ～ 7 は当選限定。8 と 9 はハズレもあります。",366,557,21,GOLD,false);
            text("数字キーで試演   /   C でタブ切替   /   Esc で戻る",576,643,20,GRAY);
            return;
        }
        boolean cmp=d&&root.galleryMode>0;for(int i=0;i<(d?(cmp?15:21):9);i++){
            int x=99+322*(i%3),y=149+(d?60:70)*(i/3);
            boolean on=(hover<0?root.selection:hover)==i;
            int col=d?i>=12?GOLD:i>=8?RED:i>=4?MINT:BLUE:i==root.stage?MINT:GRAY;
            plate(x,y,310,d?53:60,on?WHITE:blend(col,INK,.54),on?0x345877:0x1c304b);
            if(d){
                String type=cmp&&i>=12?"ST":i>=18||i==16?"ST":i>=12?"特別":i>=8?"SPSP":i>=4?"SP":"弱SP";
                text(type,x+41,y+29,15,col);label(i<12||cmp?TITLES[i]:EXTRAS[i-12],x+84,y+29,20,WHITE,false);
                if((i<12||cmp)&&root.seen[i]>0)gem(x+290,y+30,10,MINT);
            }else{
                String l=i<6?STAGES[i]:i==6?"演出カスタム  C":i==7?"全音声  "+(root.audio.muted?"OFF":"ON"):"戻る";
                if(i<6)gem(x+34,y+30,15,World.tint[i][8]);text(l,x+160,y+29,21,col);
            }
        }
        if(cmp){
            text("決着比較   /   同じ５図柄で、リーチから停止までを再生",576,492,22,WHITE);
            text("比較用の演出です。通常の抽選では星核覚醒は成功確定です。",576,535,17,GRAY);
            text("C でタブ切替    /    矢印で選択    /    Enter で再生    /    Esc で戻る",576,602,18,MINT);
        }else if(d){
            String[] demos={"虹×4 ＋ プチュン  [ R ]","3R ＋ 右打ち  [ T ]","昇格成功  [ U ]","昇格失敗・通常へ  [ I ]","昇格失敗・RUSHへ  [ O ]","ビッグボーナス  [ B ]"};
            for(int i=0;i<6;i++){
                int x=99+322*(i%3),y=i<3?576:633,w=310;
                plate(x,y,w,46,i==2?GOLD:MINT,inside(x,y,w,46)?0x355282:0x192846);
                text(demos[i],x+w/2,y+23,20,i==2?GOLD:WHITE);
            }
        }
        else{
            plate(108,379,935,56,0x56889b,inside(108,379,935,56)?0x345877:0x192e47);
            text("音量設定   [ L ]        ボイス  "+root.audio.get(0)+"%      効果音  "+root.audio.get(1)+"%      BGM  "+root.audio.get(2)+"%",575,406,22,MINT);
            if(root.freePlay){
                label("試遊設定",125,479,23,MINT,false);
                for(int k=1;k<=6;k++){
                    int x=267+70*(k-1);
                    boolean on=root.setting==k;
                    plate(x,450,63,57,on?GOLD:0x456179,on?0x6a4519:0x192e47);
                    text(""+k,x+31,478,25,on?GOLD:root.canSet()?WHITE:GRAY);
                }
                plate(705,450,339,57,MINT,inside(705,450,339,57)?0x345877:0x192e47);
                String cue=root.audio.muted||root.audio.get(SoundLevels.VOICE)==0?"消音中":root.voiceTest<0?"ミナの声を試聴":root.voiceTest<10?STORY[root.voiceTest]:Mina.SUB[root.voiceTest];
                text("▶  "+cue,875,467,Math.min(20,306/(cue.length()+2)),WHITE);
                text("P  次の声    "+(root.voiceTest+1)+" / 56",875,494,15,MINT);
                text("通常 1/"+Rules.ODDS[root.setting-1]+"     ST 1/"+HIGH+" ・ "+ST+"回      /      "+
                        (root.canSet()?"数字キーでも設定を選択できます":"通常時に発射を止め、盤面と保留が空になると変更できます"),576,550,18,GRAY);
            }else{
                text("発射・停止はクリック。右のバーをドラッグして調整。最大４保留。",576,470,19,WHITE);
                text("７揃いはRUSH突入。RUSH中の大当りで残り回数が12に戻ります。",576,507,19,WHITE);
                text("PUSHは演出用です。押さなくても結果は変わりません。",576,544,19,WHITE);
            }
            text("Esc で戻る    /    D 演出図鑑    /    A 自動    /    X 速度    /    M 消音",576,606,18,GRAY);
        }
    }
    void chest(int x,int y,double k,boolean open){
        AffineTransform old=g.getTransform();g.translate(x,y);g.scale(k,k);
        box(-16,-17,32,17,INK);box(-14,-15,28,13,0xa24824);box(-12,-13,24,3,0xdf7b31);
        for(int a:new int[]{-12,8})box(a,-15,4,13,GOLD);
        int b=open?-13:0;box(-16,b-24,32,10,INK);box(-14,b-22,28,6,0xffa429);box(-13,b-22,26,2,GOLD);
        box(-4,-17,8,10,INK);box(-3,-16,6,8,GOLD);box(-1,-14,2,4,INK);
        if(open){glow(0,-20,27,GOLD);gem(0,-24,9,MINT);}
        g.setTransform(old);
    }
    void rays(int x,int y,int col,double s){
        AffineTransform old=g.getTransform();Composite prev=g.getComposite();g.translate(x,y);g.rotate(s*.4);
        g.setComposite(AlphaComposite.SrcOver.derive(.24f));
        for(int i=0;i<28;i++){g.rotate(PI/14);poly(col,0,0,980,-77,980,30);}
        g.setComposite(prev);g.setTransform(old);
    }
    void sparks(int cx,int cy,int col,int n,double v){
        for(int i=0;i<n;i++){
            double a=i*2.4+time*.3,d=(time*v+i*.618)%1;
            int x=cx+(int)(cos(a)*d*675),y=cy+(int)(sin(a)*d*385);
            int w=(int)(12*(1-d))+2;
            if(i%3==0)shine(x,y,w*2,WHITE);else box(x,y,w,w,i%2==0?col:GOLD);
        }
    }
    void reels(int[] ds,int mask,double size){
        for(int i=0;i<3;i++){
            int x=576+(i-1)*304,y=315+(int)(sin(time*2+i)*5);
            if((mask&(1<<i))!=0){
                Shape old=g.getClip();g.clipRect(118+i*304,134,307,360);
                double a=(time*(m.high()?7:4.6)+i*.32);
                for(int j=-1;j<2;j++)symbol(1+Math.floorMod((int)a-j+i*3,9),x,y+(int)((a-floor(a)+j)*317),size,time);
                g.setClip(old);
            }else symbol(ds[i],x,y,size,time);
        }
    }
    void gate(double q){
        int v=(int)(q*592);
        for(int j=0;j<2;j++){
            AffineTransform old=g.getTransform();if(j>0){g.translate(W,0);g.scale(-1,1);}
            for(int y=66;y<546;y+=48){
                int x=v-(y/48%2)*16;
                box(x-610,y,610,48,INK);fade(x-610,y+3,604,40,0x4a627c,0x233454);box(x-17,y+1,8,44,GOLD);
            }g.setTransform(old);
        }
    }
    // Positive distances scroll toward the target. Preserve the fractional position across phases.
    void drum(int x,int y,int goal,double distance,double size){
        Shape saved=g.getClip();
        g.clipRect(x-149,126,298,356);
        int base=(int)floor(distance);
        for(int i=base-1;i<=base+2;i++){
            double h=(i-distance)*318;
            if(abs(h)<330)symbol(Math.floorMod(goal-1-i,9)+1,x,y+(int)h,size,time);
        }
        g.setClip(saved);
    }
    void rolling(int x,int y,int n,double remaining,double speed,double size){
        if(remaining>0)drum(x,y,n,remaining*speed,size);
        else symbol(n,x,y+(int)(12*sin(-remaining*32)*exp(remaining*16)),size,time);
    }
    void spin(int n){
        rolling(272,310,n,.46-p,8.7,.94);
        rolling(880,310,m.right(),.78-p,8.7,.94);
        drum(576,310,n,(t.route()==-2?2.85:5.85)+(1-p)*7,.94);
    }
    void reach(int n){
        symbol(n,272,310,.94,time);symbol(n,880,310,.94,time);
        drum(576,310,n,2.45+3.4*pow(1-p,1.22),.94);
        for(int j:new int[]{-1,1}){
            int x=576+j*155;
            poly(GOLD,x,310,x+18*j,292,x+18*j,328);
        }
        plate(424,476,304,50,GOLD,INK);text("中央に  "+n+"  が止まれば大当り",576,500,18,WHITE);
    }
    void settle(int n){
        int right=m.right();boolean reach=t.route()!=-2;
        double start=t.route()==-2?2.85:t.route()==-1?2.45:2.15;
        // One extra symbol passes the line on a miss. No arbitrary final-frame digit replacement.
        double goal=m.failed()?-1:0;
        double u=sat(p/.8),d=goal+(start-goal)*pow(1-u,1.87);
        if(p>.80)d-=.041*sin((p-.8)*PI*8)*exp(-10*(p-.8));
        double e=t.route()<0?1:ease(p*3);
        for(int i:new int[]{-1,1}){
            symbol(i<0?n:right,576+i*mix(455,304,e),mix(159,310,e),.34+.6*e,time);
        }
        drum(576,310,n,d,.94);
        if(reach){
            plate(381,81,390,52,GOLD,INK);
            text("中央に  "+n+"  が止まれば大当り",576,106,22,WHITE);
            for(int j:new int[]{-1,1}){
                int x=576+j*146;
                poly(GOLD,x,310,x+19*j,293,x+19*j,327);
            }
        }
    }
    void miss(int n){
        boolean reach=t.route()!=-2;
        for(int i=0;i<3;i++)symbol(m.digits[i],272+i*304,310,.94,time);
        double u=smooth(p*5);int cool=0x9ed8ff;
        veil(21,69,1110,468,0x081730,(int)(u*(reach?109:56)));
        int y=310+(int)(u*4);
        symbol(m.digits[1],576,y,.94,time);
        if(p>.1){
            for(int j:new int[]{-1,1}){
                int x=576+j*143;
                line(x,y-45,x,y+45,7,cool);line(x,y-45,x-19*j,y-45,7,cool);line(x,y+45,x-19*j,y+45,7,cool);
            }
            String l=m.digits[0]+"   "+m.digits[1]+"   "+m.digits[2];
            if(reach){plate(385,83,382,52,cool,INK);text("狙い  "+n+"     /     停止  "+m.digits[1],576,108,22,WHITE);}
            plate(371,447,410,74,cool,0x102039);
            if(t.revive()){text("？",419,482,37,GOLD);}else mark(418,483,false,cool);
            text(t.revive()?"図柄停止":"ハズレ",522,482,31,WHITE);text(l,687,482,25,cool);
        }
        if(t.revive()&&p>.66){glow(576,307,(int)(390*(p-.66)),GOLD);shine(576,310,(int)(97*(p-.66)),WHITE);}
    }
    void revive(int n){
        veil(0,66,W,475,INK,132);
        symbol(n,272,310,.94,time);symbol(n,880,310,.94,time);
        double u=smooth((p-.17)/.44);
        drum(576+(int)((1-u)*sin(time*54)*6),310,n,-1+u,.94);
        if(p<.61){glow(576,310,(int)(68+u*75),GOLD);splash("再始動！",576,134,54,GOLD);}
        else {rays(576,299,GOLD,time);sparks(576,319,GOLD,96,.91);splash("復 活 ！",576,449,83,GOLD);}
    }

    static final int[] TINT={0x278dff,0x25ed79,0xff3439};
    int hue(double offset){return Color.HSBtoRGB((float)(offset+time*.53),.78f,1f)&0xffffff;}
    int tierColor(int level,double offset){return level<4?TINT[level-1]:hue(offset);}
    void rail(int level){
        int depth=level*2+3;
        for(int side:new int[]{-1,1}){
            int y=side<0?69:540-depth;
            for(int i=0;i<72;i++){
                int x=16*i,c=tierColor(level,i/72.);
                box(x,y,16,depth,c);
                if(Math.floorMod(i-side*(int)(time*level*9),24)<4)box(x,y,16,3,WHITE);
            }
            for(int j=0;j<level;j++){
                int x=576+side*(518-j*26),a=tierColor(level,.15*j+(side+1)*.25);
                int h=40+(int)(9*sin(time*8+j));
                poly(a,x,79,x+side*19,79,x+side*19,79+h+14,x,79+h);
                poly(a,x,530,x+side*19,530,x+side*19,530-h-14,x,530-h);
            }
        }
    }
    void badge(int level){
        int col=tierColor(level,.3);
        rail(level);
        int w=100+level*14;
        poly(INK,576-w-6,70,582+w,70,548+w,150,604-w,150);
        poly(col,576-w,70,576+w,70,545+w,146,607-w,146);
        poly(0x101b32,584-w,73,568+w,73,541+w,140,611-w,140);
        for(int j=0;j<level;j++)gem(506-(level-1)*7+14*j,108,10,tierColor(level,j*.28));
        splash("×"+level,598,105,47+level*4,col);
        if(level==4)for(int j=0;j<18;j++)box(456+j*13,138,14,7,hue(j/18.));
    }
    void prismType(String str,int x,int y,int size){
        Shape path=face(str,size).createGlyphVector(g.getFontRenderContext(),str).getOutline();
        var b=path.getBounds();var old=g.getTransform();g.translate(x,y);g.shear(-.13,0);g.translate(-b.getCenterX(),-b.getCenterY());
        stroke(path,size*.21f,INK);stroke(path,size*.136f,WHITE);stroke(path,size*.085f,INK);
        Color[] colors=new Color[9];float[] steps=new float[9];
        for(int j=0;j<9;j++){steps[j]=j/8f;colors[j]=new Color(hue(j/8.));}
        g.setPaint(new LinearGradientPaint(b.x,b.y,b.x+b.width,b.y+b.height,steps,colors));g.fill(path);g.setTransform(old);
    }
    void restart(int level,int[] d){
        int col=tierColor(level,.3);
        reels(d,2,.86);veil(0,66,W,475,INK,158);
        rays(576,307,col,time*level);
        if(level>=3){
            for(int i=0;i<level*10;i++){
                double angle=i*2.40+time*.25;
                double dist=(time*1.7+i*.62)%1;
                int x=(int)(cos(angle)*720),y=(int)(sin(angle)*420);
                line(576+(int)(x*dist),303+(int)(y*dist),576+(int)(x*(dist+.11)),303+(int)(y*(dist+.11)),3+i%5,tierColor(level,i*.1));
            }
        }
        rail(level);
        double enter=ease(p*4),impact=sin(PI*sat((p-.16)*5));
        if(level==2){
            int x=576-(int)(382*enter);
            tool(x,310,5.5,enter*2*PI-.64,col);
            gem(576+(int)(377*enter),282,49,col);
            shine(576+(int)(355*enter),260,19,WHITE);
        }
        else for(int side:new int[]{-1,1}){
            int x=576+side*(int)(390+(1-enter)*390-15*impact);
            tool(x,314,level==4?7.6:6.5,-side*(.6+PI*2*(1-enter)),tierColor(level,side*.26));
        }
        sparks(576,305,col,level*level*9,.55+.21*level);
        var old=g.getTransform();g.translate(576,304);g.rotate(-.064);
        double zoom=.65+.35*enter+.09*impact;g.scale(zoom,zoom);
        int w=173+level*45;
        for(int side:new int[]{-1,1}){
            for(int j=0;j<level;j++){
                int x=side*(w+36*j),y=35-j*17;
                if(level==2)break;
                poly(tierColor(level,j*.24),x,y-66,x+side*95,y-97,x+side*26,y-22,x,y-10);
            }
        }
        poly(INK,-w,-85,-w+42,-122,w,-122,w,88,w-42,122,-w,122);
        for(int side:new int[]{-1,1})for(int j=0;j<30;j++)
            box(-w+40+(w-40)*2*j/30,side*112-3,(w-40)*2/30+1,7,tierColor(level,j/30.));
        if(level==4){
            prismType("再始動",-123,0,107);prismType("×4",174,0,162);
        }else{
            splash("再始動",-91,0,63+level*7,col);splash("×"+level,129,0,95+level*12,col);
        }
        g.setTransform(old);
        gem(576,170,30+level*4,col);shine(564,149,14,WHITE);
        if(level==4){plate(409,447,334,60,GOLD,INK);text("大当り確定！",576,476,31,GOLD);}
        else for(int j=0;j<level;j++)gem(576+50*j-25*(level-1),465,19,col);
    }
    void blackout(){
        box(0,0,W,H,0);
        double u=1-ease(m.age/112.);
        if(u>0)g.drawImage(prior,0,304-(int)(237*u),W,(int)(474*u),null);
        int w=(int)(574*(1-smooth((m.age-62)/113.)));
        if(w>0){glow(576,304,80,BLUE);box(576-w,302,w*2,4,WHITE);}
        if(m.age<209)shine(576,304,(int)(33*(1-smooth((m.age-108)/101.))),WHITE);
    }
    void dropFilm(boolean win){
        int col=win?GOLD:t.route()>=8?RED:MINT;
        double travel=Drop.travel(m.phase,m.age),s=(m.age-Drop.impact(m.phase))/1000.;
        if(travel<=0)return;
        var old=g.getClip();g.clipRect(0,68,W,470);
        int y=61+(int)(219*travel);
        for(int j=0;j<22;j++){
            int x=576+(int)(sin(j*39)*435),v=(int)((m.age*1.7+j*199)%620)-20;
            line(x,v,x,v+(int)(travel*90),2+j%5,j%3==0?WHITE:col);
        }
        glow(576,y,240,col);
        if(s>=0){
            int radius=(int)(80+s*1040);
            var composite=g.getComposite();g.setComposite(AlphaComposite.SrcOver.derive((float)(1-sat(s*1.45))));
            for(int k=0;k<3;k++){
                int rad=radius+k*44;
                g.setStroke(new BasicStroke(11-4*k));g.setColor(World.c(k==0?WHITE:col));
                g.drawOval(576-rad,280-rad,rad*2,rad*2);
            }
            for(int j=0;j<22;j++){
                double angle=j*2.4;
                int x=576,v=280;
                for(int k=1;k<=6;k++){
                    int nx=576+(int)(cos(angle+.15*sin(k*16+j))*radius*k/5);
                    int ny=280+(int)(sin(angle+.15*sin(k*16+j))*radius*k/5);
                    line(x,v,nx,ny,7-k,col);x=nx;v=ny;
                }
            }
            g.setComposite(composite);
        }
        g.setClip(old);
    }
    void spectrum(int cx,int cy){
        var state=g.getTransform();g.translate(cx,cy);g.rotate(time*1.7);
        for(int j=0;j<48;j++){
            int c=hue(j/48.);
            g.rotate(PI/24);poly(c,0,0,940,-63,940,63);
            poly(blend(c,WHITE,.42),0,0,940,-21,940,12);
        }
        g.setTransform(state);
    }
    void jackpot(int[] d){
        double sec=m.age*.001;
        double hit=exp(-sec*6),beat=pow(.5+.5*cos(2*PI*(13.5*sec+2.8*sec*sec)),3);
        double pulse=pow(.5+.5*cos(2*PI*(4.5*sec+.93*sec*sec)),4);
        if(!m.compare&&m.age<760)spectrum(576,304);
        rays(576,305,GOLD,time*3);sparks(576,307,GOLD,145,1.61);
        rail(4);
        var old=g.getTransform();
        g.translate(576+12*hit*sin(sec*87),300+10*hit*cos(sec*74));
        for(int j=-1;j<=1;j++){
            double bounce=exp(-max(0,sec-.083*(j+1))*6)*sin(max(0,sec-.083*(j+1))*24);
            symbol(d[j+1],j*(304+(int)(pulse*9)),(int)(bounce*38+sin(sec*29+j*2)*7),.94+.21*abs(bounce)+.075*pulse,time);
        }
        g.setTransform(old);
        for(int side:new int[]{-1,1}){
            int y=300+(int)(pulse*26);
            tool(576+side*483,y,3.45,side*(-.63+.24*pulse),hue(side*.21));
        }
        splash("大 当 り",576,446,95+(int)(hit*32+beat*5),GOLD);
        for(int side:new int[]{-1,1})shine(576+side*262,444,21+(int)(beat*20),WHITE);
    }
    // Pixel-art companion in ordinary play. The portrait only appears in the journal.
    void miner(int x,int y,double scale){
        var old=g.getTransform();g.translate(x,y);g.scale(scale,scale);
        int step=(int)(sin(time*5)*1.5);
        for(int side:new int[]{-1,1}){
            box(side*4-3,-9+step*side,6,9,INK);box(side*4-2,-5+step*side,4,4,0x945342);
        }
        g.translate(0,-abs(step));
        box(-9,-19,18,13,INK);box(-7,-17,14,9,0x108a91);box(-4,-15,8,3,MINT);
        box(-12,-30,24,15,INK);box(-10,-30,20,11,0x14536b);
        box(-7,-28,14,10,0xffc392);box(-8,-30,17,4,0x123454);box(-6,-27,5,3,0x123454);
        box(-11,-23,3,7,0x17bbbf);box(8,-23,3,7,0x17bbbf);
        for(int a:new int[]{-3,4})box(a,-24,2,time%3.4<3.23?4:1,INK);
        box(-10,-34,21,5,0xf68623);
        for(int a:new int[]{-8,2}){box(a,-35,8,6,GOLD);box(a+1,-34,6,4,INK);box(a+2,-33,3,1,BLUE);}
        box(-7,-18,15,3,0xfc6620);box(-12,-16,5,3,0xff9222);box(-9,-16,7,2,GOLD);
        box(8,-14,6,5,0xffc580);box(-10,-14,4,6,0x863c30);g.setTransform(old);
    }
    static final class Portrait {
        static final BufferedImage MINA=read();
        static BufferedImage read(){
            try(var input=Show.class.getResourceAsStream("/vein/mina.png")){
                BufferedImage image=javax.imageio.ImageIO.read(input);
                var b=new BufferedImage(435,580,BufferedImage.TYPE_INT_ARGB_PRE);
                var q=b.createGraphics();
                q.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                q.drawImage(image,0,0,435,580,null);q.dispose();return b;
            }catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}
        }
    }
    static final String[] STORY={"鉱山ガイド  ミナ","風車の草原","夕暮れの港","水晶洞窟","溶岩鉱山","月影の遺跡","天空の城塞","星脈回廊","相棒のピッケ","最後の鉱脈"};
    static final String[] QUOTE={"私、鉱山ガイドのミナっていうんだ。","あの風車の下に、入り口があるよ！","やった、宝の地図だ！","ねえ、聞こえる？ 水晶の音。","足元、気をつけてね。","月の光で、扉が開くんだ！","うわあ、雲の上にお城がある！","星のかけら、一緒に集めよっ！","この子はピッケ、私の相棒だよ！","あと少し、最後まで一緒に掘ろう！"};
    static final String[] NOTE={"光る鉱石が大好き。夢は星の鉱脈を見つけること。","羽根の影が指す先に、古い坑道の入口がある。","干潮の一時間だけ、海底へ続く線路が現れる。","七色の結晶が鳴り合うと、隠れた道が光る。","溶岩を渡るトロッコは、ブレーキが壊れたまま。","石柱に彫られた三日月を満月に重ねてみよう。","雲の上にそびえる城。その動力は地下の星の石。","七つの鉱石をつなぐ、星の光でできた回廊。","迷子のミナを助けた、小さな採掘ロボット。","最後のひと掘りまで、ふたりの冒険は続く。"};
    void journal(){
        int page=m.page(),rd=m.chapter()+1, maxR=m.target/PER_ROUND;
        int stage=page>0&&page<8?page-1:page==9?6:m.stage;
        int accent=page==9?GOLD:page==0?MINT:World.tint[stage][2];
        double age=m.pageTime/1000.,enter=ease(age/.43);
        world.draw(g,stage,time);
        veil(0,66,W,474,INK,44);
        var clip=g.getClip();g.clipRect(0,66,W,474);
        int x=(int)((1-enter)*-320);
        glow(231,310,268,accent);
        for(int i=0;i<14;i++){
            int a=(int)((i*77+time*25)%500),b=492-(int)((i*57+time*53)%382);
            shine(a,b,4+(int)(3*cos(time*4+i)),accent);
        }
        if(page==8){bot(x+224,488,8.0,time,true);glow(x+248,192,48,GOLD);}
        else g.drawImage(Portrait.MINA,x+14,82+(int)(4*sin(time*3)),null);
        // Each chapter enters on the actual tenth capture, independent of frame rate.
        var tr=g.getTransform();g.translate((1-enter)*230,0);
        poly(0x071728,464,84,1118,84,1118,150,439,150);
        poly(accent,458,84,477,84,452,150,433,150);
        label("ROUND",498,117,26,accent,false);
        label(rd+" / "+maxR,624,116,41,WHITE,false);
        label("右打ち",901,115,35,GOLD,false);
        for(int k=0;k<3;k++){
            int a=1025+25*k;poly(sin(time*10-k)>0?GOLD:WHITE,a,100,a+12,100,a+25,116,a+12,132,a,132,a+12,116);
        }
        veil(455,213,663,207,0x031027,209);
        box(455,213,7,207,accent);
        label(page==0||page==8?"仲間図鑑":"ミナの探検手帳",485,242,22,accent,false);
        label(STORY[page],482,297,55,WHITE,false);
        String note=m.journal.episode==1&&rd==2?"ピッケと二人、干潮の浜へ地図を探しに。":m.journal.episode==1&&rd==3?"地図の箱で、最初の一石を見つけた！":NOTE[page];
        label(note,485,352,24,WHITE,false);
        label(QUOTE[page],485,391,27,GOLD,false);
        g.setTransform(tr);
        plate(47,445,1058,81,accent,0x09172b);
        for(int i=0;i<10;i++){
            boolean lit=i<m.paidCount%10;
            if(lit)glow(84+i*47,486,28,accent);
            gem(84+i*47,485,18,lit?MINT:0x2e425f);
        }
        text("入賞 "+(m.paidCount%10)+" / 10",640,484,29,WHITE);
        box(743,460,2,48,0x4d6f82);
        text("払出 ＋"+m.bonusPaid+" 玉",917,484,34,GOLD);
        if(age<.23)veil(0,66,W,474,accent,(int)(75*(1-age/.23)));
        g.setClip(clip);
    }
    static final class Illustrations {
        static final BufferedImage ATLAS=load();
        static BufferedImage load(){
            try(var in=Show.class.getResourceAsStream("/vein/bonus.png")){
                return javax.imageio.ImageIO.read(in);
            }catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
        }
    }
    static final String[] ENEMY={"坑道の亡者","紅蓮の猪武者","紫晶竜"};
    static final String[] CALL={"ボーナス","ビッグボーナス","スーパービッグボーナス","右打ちしてね！"};
    void picture(int col,int row){
        BufferedImage atlas=Illustrations.ATLAS;
        int w=atlas.getWidth()/2,h=atlas.getHeight()/3;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // Crop the edges, keeping the faces and hands above the caption strip.
        g.drawImage(atlas,0,66,W,540,col*w+4,row*h+28,(col+1)*w-4,row*h+307,null);
        g.setPaint(new GradientPaint(0,320,new Color(0,0,0,0),0,540,new Color(3,4,24,205)));
        g.fillRect(0,320,W,220);
    }
    void marquee(String words,int y,int size,int color){
        int h=(int)(size*(.80+.20*ease(5*p)+.065*sin(PI*sat(p*5))));
        splash(words,576,y,h,color);
    }
    void jewelBorder(int accent){
        for(int j=0;j<24;j++){
            int x=j*48;
            int col=accent==0?hue(time*.45+j/24.):blend(accent,WHITE,.38+.37*cos(j*.8-time*10));
            box(x,68,47,6,col);box(x,533,47,6,col);
            if(j%3==0)shine(x+21,82+(j%2)*431,6+(int)(4*cos(time*7+j)),WHITE);
        }
    }
    void callout(){
        int tier=m.grade(),col=tier==2?GOLD:tier==1?0xff8766:0x62dbff;
        if(tier==2){
            picture(0,0);jewelBorder(0);
            for(int j=0;j<27;j++){
                int x=(j*193+71)%W,y=80+(int)((j*107+126*time)%417);
                if(x<380||x>780)shine(x,y,8+(int)(7*cos(time*6+j)),j%2==0?WHITE:GOLD);
            }
        }else{
            fade(0,66,W,474,tier==1?0x83112d:0x0c4482,0x08091e);
            rays(576,279,col,time*.52);glow(576,279,270,col);sparks(576,255,col,67,1.2);
            for(int side:new int[]{-1,1})for(int j=0;j<4;j++)
                gem(576+side*(142+94*j),181+(int)(18*sin(j+time*3)),34-4*j,col);
            gem(576,180,76+(int)(6*sin(time*6)),tier==1?GOLD:MINT);
            jewelBorder(col);
        }
        int y=tier==2?389:326;
        marquee(CALL[tier]+"！",y,tier==2?83:tier==1?109:123,col);
        plate(258,451,636,59,col,INK);
        text(tier==2?(m.paidCount==30?"10R  ＋  星脈RUSH   /   4Rから再開":"10R  ＋  星脈RUSH"):tier==1?"3R  ＋  星脈RUSH":"3R  ボーナス",576,479,31,WHITE);
    }
    void arrow(){
        fade(0,66,W,474,0x101737,0x260f19);jewelBorder(GOLD);
        for(int j=0;j<22;j++){
            int x=(int)((j*147+time*610)%1460)-265,y=97+(j*93)%399;
            box(x,y,90+j*4,3,j%2==0?0x854522:0x5a2933);
        }
        int delta=(int)(22*sin(time*10)-165*(1-ease(6*p)));
        var tr=g.getTransform();g.translate(delta,0);
        for(int i=0;i<3;i++){
            int h=10*i;
            poly(i==0?INK:i==1?GOLD:0xd73213,131+h,236+h,783+h,236+h,783+h,146+2*h,1061-2*h,301,783+h,456-2*h,783+h,366-h,131+h,366-h);
        }
        for(int j=0;j<3;j++){
            int x=823+49*j;
            poly(sin(time*15-j*1.3)>0?WHITE:GOLD,x,261,x+22,261,x+57,300,x+22,339,x,339,x+35,300);
        }
        splash("右打ちしてね！",474,299,79,WHITE);g.setTransform(tr);
        text(m.paidCount==30?"ROUND   04    /    10":"大入賞口を狙え！",576,150,40,GOLD);
        plate(178,445,796,62,GOLD,INK);text("自動で右打ちします   /   操作は不要です",576,475,32,WHITE);
    }
    void duel(){
        int col=new int[]{MINT,0xff7749,0xd4a0ff}[m.enemy];
        switch(m.phase){
            case DUEL->{
                picture(1,m.enemy);jewelBorder(col);
                plate(55,96,402,63,GOLD,INK);text("10R 昇格チャレンジ",256,126,34,GOLD);
                marquee("VS  "+ENEMY[m.enemy],411,80,col);
                text("勝利で残り７ラウンドを獲得！",576,493,29,WHITE);
            }
            case SWING->{
                picture(0,1);jewelBorder(GOLD);
                double d=ease((p-.15)*1.6);
                for(int i=0;i<12;i++){
                    int x=(int)(1410*d)-100-i*28;
                    if(x>0&&x<W+150)line(x,126,x-163,461,3,i%2==0?GOLD:WHITE);
                }
                marquee("渾身の一撃！",444,75,GOLD);
            }
            case CHANCE->{
                picture(0,1);veil(0,66,W,474,INK,118);jewelBorder(RED);
                splash("撃破で10R！",576,151,61,GOLD);
                int y=296+(int)(sin(time*13)*6);
                glow(576,y,203,RED);plate(361,y-58,430,149,GOLD,0x751320);
                plate(361,y-71,430,141,WHITE,0xdf1524);
                splash("PUSH",576,y,91,WHITE);
                plate(340,403,472,21,WHITE,INK);box(345,408,(int)(462*(1-p)),11,GOLD);
                text("クリック  /  SPACE    時間切れで自動発動",576,476,29,WHITE);
            }
            case IMPACT->{
                picture(1,m.enemy);int x=(int)(1230*ease(p*3));
                line(40,512,x,512-(int)(409*ease(p*3)),29,GOLD);
                line(40,512,x,512-(int)(409*ease(p*3)),12,WHITE);
                sparks(576,300,GOLD,84,2.5);veil(0,66,W,474,WHITE,(int)(185*sin(p*PI)));
            }
            case PROMOTE->{
                picture(0,2);jewelBorder(0);
                marquee("勝利！  10R昇格",403,88,GOLD);
                plate(253,462,646,52,GOLD,INK);text("＋７ラウンド   /   星脈RUSH 確定！",576,487,28,WHITE);
            }
            case DEFEAT->{
                picture(1,m.enemy);veil(0,66,W,474,0x081424,139);jewelBorder(GRAY);
                marquee("撃破ならず…",283,88,GRAY);
                plate(195,402,762,79,m.big?GOLD:BLUE,INK);
                text(m.big?"3R終了  ＋450玉   /   星脈RUSH 突入！":"3R終了  ＋450玉   /   通常へ戻ります",576,440,34,m.big?GOLD:WHITE);
            }
            default->{}
        }
    }
    void scene(){
        if(m.bowlScene()){bowlShow.paint(this);return;}
        if(m.phase==IDLE){reels(m.digits,0,.94);return;}
        int r=t.route(),n=t.digit(),color=m.custom.color(t),a=color==5?Color.HSBtoRGB((float)time%1,.72f,1f):ORBS[color];
        int[] d={n,n,n};
        switch(m.phase){
            case SHIFT->{reels(m.digits,0,1);gate(min(1,min(p,1-p)*3.4));if(p>.26&&p<.74)splash(STAGES[t.stage()],576,302,82,GOLD);}
            case PRE->{
                if(m.custom.quiet){
                    double travel=(1-p)*4.4;
                    drum(272,310,n,.46*8.7+travel,.94);
                    drum(880,310,m.right(),.78*8.7+travel,.94);
                    drum(576,310,n,(t.route()==-2?2.85:5.85)+7+travel,.94);
                    break;
                }
                reels(m.digits,0,.84);veil(0,66,W,475,INK,110);
                switch(t.cue()){
                    case 1->{glow(570,268,237,GOLD);bot(576,400,7,time,false);}
                    case 2->{for(int i=0;i<19;i++){int x=i*63;box(x,66,55,(int)(50+40*sin(p*22+i)),0x403348);}}
                    case 3->{for(int i=0;i<13;i++){int x=(int)((i*137+1700-p*960)%1400),y=(int)((p*480+i*31)%480)+64;line(x,y,x+108,y-54,5,GOLD);shine(x,y,22,WHITE);}}
                    case 4->{rays(576,297,RED,time);gem(576,283,111,RED);}
                    case 5->{glow(576,252,214,GOLD);tool(576,272,5.4,2*p-1,GOLD);}
                    case 6->{for(int i=0;i<11;i++){int x=i*113;for(int j=0;j<8;j++){int dx=(int)(sin(j*13+i)*56);line(x,66+j*59,x+dx,125+j*59,10,Color.HSBtoRGB((i*.08f+(float)p)%1,.7f,1));x+=dx;}}}
                }
                splash(CUES[t.cue()],576,414,59,t.cue()>=4?GOLD:a);
            }
            case SPIN->{
                if(t.rush())rays(576,298,GOLD,time*3);
                spin(n);
                if(color>=1){gem(86,132,32,a);text(COLORS[color],86,183,15,WHITE);}if(!t.rush())badge(m.repeat+1);}
            case REPEAT->restart(m.repeat+1,d);
            case REACH->{reach(n);splash("リーチ！",576,130,55,GOLD);if(r>=0&&p>.67)sparks(576,306,a,55,1.3);}
            case PAUSE->{
                double hold=p;p=1;reach(n);p=hold;
                veil(0,68,W,472,INK,(int)(203*smooth(p*2)));
                int gap=(int)(220*(1-smooth(p)));
                for(int side:new int[]{-1,1}){
                    int x=576+side*gap;
                    line(x,304,x+side*75,304,3,MINT);
                    shine(x,304,10,WHITE);
                }
                glow(576,304,(int)(92*p),MINT);
            }
            case BRANCH->{
                double saved=p;p=1;reach(n);p=saved;
                veil(0,66,W,480,INK,158);rays(576,302,a,time);
                dropFilm(false);
                if(m.age>Drop.impact(BRANCH))splash(r>=8?"深層突入":"発 展",576,439,72,GOLD);
            }
            case TITLE,ACTION,CUT,PUSH,DECIDE->{
                world.draw(g,MAP[r],time);veil(0,66,W,475,INK,100);
                int col=r>=8?GOLD:r>=4?RED:MINT;
                if(color==5)col=Color.HSBtoRGB((float)time%1,.73f,1f);
                double q=m.phase==TITLE?0:m.phase==ACTION?smooth(p):1;
                if(m.phase==DECIDE)decision=smooth((p-.065)/.47);else decision=0;
                win=t.hit()&&!t.revive();
                episode(r,q,col);
                if(m.phase==TITLE){veil(0,66,W,475,INK,130);splash(TITLES[r],576,282,65+(int)(ease(p)*15),col);
                    if(m.mina.line<14){plate(319,436,514,54,col,INK);text(QUEST[r],576,460,23,WHITE);}
                    text(r>=12?"R U S H":r>=8?"S P  ×  S P":r>=4?"S P   R E A C H":"C H A L L E N G E",576,389,23,WHITE);}
                else if(m.phase==ACTION){
                    plate(343,83,466,57,col,INK);text(QUEST[r],576,110,22,WHITE);
                    plate(405,486,342,40,0x527293,INK);
                    for(int j=0;j<3;j++)box(426+101*j,501,94,10,0x314058);
                    for(int j=0;j<3;j++)box(426+101*j,501,(int)(94*sat(p*3-j)),10,col);
                    for(int j:new int[]{1,-1})symbol(n,576+j*489,143,.31,time);
                }else if(m.phase==CUT){
                    AffineTransform old=g.getTransform();g.translate((int)(W*(1-ease(p*4))-W*smooth((p-.8)*5)),0);poly(INK,0,218,1152,100,1152,379,0,508);poly(col,0,229,1152,111,1152,368,0,497);
                    poly(0x172440,0,242,1152,124,1152,355,0,484);
                    bot((int)(221+50*p),462,7.1,time,true);splash(r>=8?"限界突破！":"いけるぞ！",713,289,78,col);g.setTransform(old);
                }else if(m.phase==PUSH){
                    veil(0,66,W,475,INK,109);glow(576,321,208,GOLD);
                    int y=m.pressed?287:270+(int)((1-ease(p*5))*115)+(int)(sin(time*12)*5);
                    plate(401,290,350,107,WHITE,0x762029);plate(401,y,350,103,GOLD,0xd9202e);
                    splash(m.pressed?"一 撃 !":"PUSH",576,y+50,62,WHITE);
                    box(410,423,(int)(332*(1-p)),8,GOLD);text(m.pressed?"発動！":"SPACE  /  クリック   •   時間切れで自動発動",576,465,21,WHITE);
                }else{
                    resolve(r,t.hit()&&!t.revive(),col);
                }
            }
            case SETTLE->settle(n);
            case MISS->miss(n);
            case REVIVE->revive(n);
            case RETURN->{reels(m.digits,0,.94);if(m.demo)veil(0,66,W,475,INK,(int)(smooth(p)*145));}
            case STRIKE->{
                if(r>=0&&!t.revive()){
                    world.draw(g,MAP[r],time);decision=smooth(m.age/260.);win=true;
                    episode(r,1,GOLD);
                }else reels(d,0,.96);
                veil(0,66,W,474,INK,110);
                if(m.age>=Drop.impact(STRIKE)){
                    spectrum(576,280);
                    sparks(576,291,WHITE,110,1.3);
                }
                dropFilm(true);
            }
            case WIN->{
                if(Journal.seventh(m)){chapters.gate(this);break;}
                jackpot(m.earlySeven()&&m.age>=2150?new int[]{7,7,7}:d);
                if(r>=0&&!t.revive()&&!m.compare&&m.age<1660){
                    plate(399,87,354,51,GOLD,INK);text(SUCCESS[r],576,112,26,WHITE);
                }
                if(m.earlySeven()&&m.age>=2150)splash("７ 昇 格",576,128,55,GOLD);
            }
            case ANNOUNCE->callout();
            case AIM->arrow();
            case DUEL,SWING,CHANCE,IMPACT,PROMOTE,DEFEAT->duel();
            case ROUND->{if(m.journal.episode>=2)chapters.page(this);else journal();}
            case BONUS->{
                if(m.chain==10){chapters.ending(this);break;}
                veil(0,66,W,475,INK,142);rays(576,303,MINT,time);
                splash(m.bonusPaid==1500?"超鉱脈 BONUS":"鉱脈 BONUS",576,175,72,GOLD);
                splash("+"+m.bonusPaid+" 玉",576,325,89,WHITE);
                text("払出完了",576,455,34,GOLD);
            }
            case ENTER->{world.draw(g,6,time);rays(576,306,GOLD,time);sparks(576,300,RED,120,1);splash(t.rush()?"RUSH 継続":"星脈 RUSH",576,282,109,GOLD);splash("ST  12 回",576,403,49,WHITE);}
            case EXIT->{world.draw(g,6,time);veil(0,66,W,475,INK,154);splash("RUSH 終了",576,257,76,MINT);splash(m.chain+" 連",576,377,65,GOLD);}
            default->{}
        }
    }
    static final String[] SUCCESS={"鉱脈発見","大物！","完成！","着地成功","開 放","鍛造成功","生 還","起動成功","解 錠","撃 破","コア破壊","覚 醒","一刀両断","直 撃","防衛成功"};
    static final String[] FAIL={"岩盤に阻まれた","糸が切れた","素材が砕けた","対岸に届かず","最後の水門が閉じた","刀身が折れた","出口をふさがれた","避雷針が壊れた","最後の鍵が折れた","砲撃を防がれた","剣を弾かれた","星核が散った","斬撃を防がれた","照準が外れた","盾が砕けた"};
    double decision; boolean win;
    void mark(int x,int y,boolean yes,int col){
        if(yes){line(x-16,y,x-4,y+13,8,col);line(x-4,y+13,x+19,y-15,8,col);}
        else{line(x-13,y-13,x+13,y+13,8,col);line(x-13,y+13,x+13,y-13,8,col);}
    }
    void shards(int x,int y,double k,int color){
        if(k<=0)return;
        for(int i=0;i<21;i++){
            int a=x+(int)(cos(i*2.39)*(55+i*5)*k),b=y+(int)(sin(i*2.39)*119*k+175*k*k);
            int size=6+i%6;box(a,b,size,size,i%4==0?WHITE:color);
        }
    }
    void resolve(int r,boolean won,int col){
        int[] targets={705,722,791,719,796,607,838,883,580,756,669,576,728,576,505};
        int tx=targets[r],ty=r==3?397:302;
        if(p<.30){
            plate(372,82,408,52,GOLD,INK);text(TITLES[r]+" ！",576,106,24,GOLD);
            if(p>.17)shine(tx,ty,(int)(sin((p-.17)/.13*PI)*50),WHITE);
            return;
        }
        int tone=won?GOLD:0x9ad8ff;
        double u=ease((p-.33)/.19);
        if(won){if(p<.75)glow(tx,ty,(int)(110*sin((p-.3)/.45*PI)),GOLD);sparks(tx,ty,GOLD,48,.68);}
        else veil(20,69,1112,470,0x081933,(int)(u*45));
        if(u>0){
            int y=82-(int)(85*(1-u));
            plate(320,y,512,68,tone,won?0x482108:0x102039);
            mark(375,y+34,won,tone);
            text(won?"成 功":"失 敗",476,y+33,29,tone);box(550,y+14,2,40,tone);
            text(won?SUCCESS[r]:FAIL[r],688,y+33,23,WHITE);
            for(int j:new int[]{1,-1})symbol(t.digit(),576+j*455,159,.34,time);
            if(p>.57&&r!=3){
                plate(340,471,472,50,tone,INK);
                text(won?"成功！  図柄揃いへ":"失敗  •  中央の図柄に注目",576,495,21,WHITE);
            }
        }
    }
    void cart(int x,int y,double rot){
        AffineTransform old=g.getTransform();g.translate(x,y);g.rotate(rot);
        bot(0,-11,3.2,time,false);plate(-74,-60,148,54,GRAY,0x435779);
        for(int i:new int[]{-45,45}){box(i-13,-13,26,26,INK);box(i-7,-7,14,14,GOLD);}
        g.setTransform(old);
    }
    void barrier(int x,int y,int col){
        line(x+36,y-93,x,y-60,12,col);line(x,y-60,x,y+62,12,col);
        line(x,y+62,x+36,y+94,12,col);glow(x,y,94,col);
    }
    void episode(int r,double q,int col){
        double k=decision;
        double b=smooth((k-.33)/.67),s=win?b:0,f=win?0:b;
        double swing=sin(PI*5*q),travel=min(1,k*2.6);
        int u=(int)(q*100);
        switch(r){
            case 0->{
                bot(339,468,5.5,time,q<1);tool(476,319,4,.45+swing*.61+1.03*travel-.95*f,GOLD);
                if(s<.47){
                    plate(595,208,234,234,0x8cf6ff,0x344973);
                    for(int i=0;i<20;i++)box(603+i%5*45,219+i/5*54,34,34,i%3==1?MINT:0x546d8d);
                    for(int i=0;i<u/11;i++)line(625+i*20,281+(i%2)*35,645+i*20,316-(i%2)*35,7,INK);
                    if(f>.2)barrier(578,322,BLUE);
                }else{glow(710,309,143,GOLD);gem(710,309,88,MINT);}
                shards(700,307,s,0x418aaa);shards(564,297,f,GOLD);
            }
            case 1->{
                box(94,393,955,96,0x216eaa);bot(322,395,4.6,time,false);
                int rodY=213+(int)(swing*26-42*travel);
                line(363,340,484,180,12,0xad6742);line(484,180,614,rodY,8,GOLD);
                int cy=424-(int)(max(0,q-.4)*124+65*travel+4*s-180*f*f);
                int x=731+(int)(f*56);
                if(f<.1)line(614,rodY,x,cy-54,3,WHITE);
                else{line(614,rodY,660,215,4,WHITE);line(x,cy-54,x-16,cy-87,3,WHITE);shine(670,230,(int)(30*(1-f)),GOLD);}
                chest(x,cy,3.2,s>.4);veil(560,394,390,95,0x176da3,205);
                for(int i=0;i<45;i++)box(630+i*5,395-(int)(abs(sin(time*7+i))*(u*.24+f*59)),8,6,BLUE);
            }
            case 2->{
                for(int j=0;j<9;j++){int a=251+j%3*99,d=155+j/3*99;plate(a,d,92,92,GRAY,0x14263e);
                    if(q*3>j/3&&j%3==1&&s<.6&&f<.33){if(j<6)gem(a+46,d+46,31,MINT);else line(a+46,d+17,a+46,d+70,13,0xcd7735);}}
                poly(GOLD,579,293,618,293,618,275,648,301,618,327,618,309,579,309);
                plate(693,192,220,230,BLUE,0x15203b);
                if(s>.2){glow(796,291,158,MINT);sword(773,344,1.24,.58);}
                else if(f<.35)text("？",803,307,88,WHITE);
                else{mark(803,307,false,RED);shards(391,255,f,MINT);}
            }
            case 3->{
                for(int j:new int[]{65,744}){box(j,451,335,82,0x332039);box(j,444,335,8,GOLD);for(int i=0;i<10;i++)box(j+i*33,443,15,28,0x936341);}
                for(int j=0;j<16;j++)box(400+j*22,508+(int)(sin(time*6+j)*7),22,38,0xfc6025);
                int x=mix(195,556,q)+(int)(101*travel+226*s-68*f);
                double jump=sat((q-.47)/.53);
                int y=431-(int)(sin(jump*1.55)*134)+(int)(32*travel+102*s+122*f*f);
                cart(x,y,-.17*jump+.17*travel+.82*f);
                if(f>.3){line(608,291,608,356,8,BLUE);poly(BLUE,586,347,630,347,608,374);}
                if(f>.6)shards(660,491,f-.5,GOLD);
                if(s>.8)glow(881,409,81,GOLD);
            }
            case 4->{
                for(int j=0;j<3;j++){
                    int a=260+j*222,d=j<2?(int)(sat(q*2.6-j)*158):(int)(q*35+travel*48+75*s-83*f);
                    plate(a,176,187,269,BLUE,0x1861ab);
                    for(int i=0;i<17;i++)box(a+8+i*10,207+(int)((i*61+time*250)%208),4,24,0x80d5ff);
                    box(a+6,183,175,255-d,0x303653);gem(a+93,382-d,29,d>150?MINT:RED);
                    if(j==2&&f>.58){line(a+30,222,a+155,369,12,RED);line(a+30,369,a+155,222,12,RED);}
                }
            }
            case 5->{
                plate(402,381,358,78,GRAY,0x3b465d);
                int h=(int)(abs(swing)*103+70*q-51*travel+72*b);
                line(299,285-h,603,295-h,20,0xbf6231);plate(535,244-h,142,96,WHITE,0x7c92ac);
                if(f<.23)sword(518,346,1.23,PI/2);
                else{line(452,345,568,345,21,0xa89272);line(602,358,716,409,25,0x699ea6);shards(589,337,f,BLUE);}
                if(s>.3)glow(617,340,122,GOLD);
                if(h<46&&k<.6)sparks(594,351,GOLD,36,2);
            }
            case 6->{
                int x=mix(214,735,q)+mix(0,164,s)-mix(0,85,f);
                plate(829,210,147,237,MINT,INK);box(885,236,38,187,MINT);
                int lava=90+(int)(q*469+f*140);
                box(0,190,lava,266,0xe93621);
                for(int i=0;i<13;i++)box(lava-32,191+i*20,65+(int)(sin(time*8+i)*32),18,GOLD);
                if(s<.93)bot(x,440-(int)(abs(swing)*47),4.6,time,f<.25);
                else{glow(902,329,121,GOLD);shine(897,337,49,WHITE);}
                int h=(int)(f*235);if(h>0){box(829,210,147,h,0x55647c);for(int a=1;a<h;a+=41)box(829,210+a,147,6,INK);if(f>.8)mark(901,324,false,RED);}
            }
            case 7->{
                for(int j=0;j<3;j++){
                    int a=260+j*312;boolean lit=j<2?q*2.6>j+1:s>.35;
                    plate(a-59,299,118,167,GRAY,0x263957);
                    int dx=j==2?(int)(91*f):0;line(a,287,a+dx,207+dx,12,WHITE);
                    gem(a,300,39,lit?GOLD:j==2&&f>.1?RED:GRAY);
                    if((int)(q*2.9)==j&&k<.58){glow(a,215,133,BLUE);line(a-63,89,a+8,138,15,WHITE);line(a+8,138,a-31,153,13,BLUE);line(a-31,153,a,226,14,WHITE);}
                    if(lit)glow(a,294,82,GOLD);
                }
                shards(884,225,f,BLUE);
            }
            case 8->{
                chest(576,443,5.1,s>.35);
                for(int j=0;j<3;j++){
                    if(j==2&&f>.3){shards(660,241,f,GOLD);continue;}
                    double a=j*2*PI/3+q*5;int x=576+(int)(cos(a)*(320-u*2.5)),y=258+(int)(sin(a)*(109-u));
                    x=mix(x,488+j*88,travel);y=mix(y,237,travel);
                    if(s<.4){gem(x,y,29,GOLD);box(x-7,y+25,14,50,GOLD);box(x,y+61,27,14,GOLD);}
                }
                if(f>.5)mark(576,374,false,RED);else glow(576,334,u+(int)(s*60),GOLD);
            }
            case 9->{
                if(s<.52){
                    for(int j=0;j<5;j++)box(740+j*34,291+j*28,350-68*j,28,0x373957);
                    for(int i=0;i<3;i++){plate(768+i*106,201,83,105,GOLD,0x5f3e74);gem(808+i*106,232,24,RED);}
                }
                bot(179,452,4.2,time,false);line(237,392,416,330,88,INK);line(237,392,416,330,61,0x51788c);glow(425,326,(int)(u*(1-b))+40,MINT);
                if(k>0&&b<.92){int ex=421+(int)(travel*312+133*s),ey=330-(int)(travel*73);
                    line(421,330,ex,ey,53,MINT);line(421,330,ex,ey,27,WHITE);}
                if(f>.05)barrier(729,277,BLUE);
                if(s>.3){glow(880,277,149,GOLD);shards(869,285,s,RED);}
            }
            case 10->{
                int v=(int)(sin(time*4)*8+54*s);
                plate(604,155+v,184,112,GOLD,0x34294d);plate(545,258+v,306,188,0xb38956,0x493964);
                for(int j:new int[]{-1,1}){
                    box(673+j*42,204+v,46,15,s>.47?INK:RED);plate(636+j*228,230+j*(int)(swing*67)+(int)(s*110),116,178,GOLD,0x3d3154);
                }
                if(s<.36){glow(696,337+v,106,RED);gem(696,337+v,53,RED);}
                else{shards(696,337,s,RED);glow(696,346,97,GOLD);}
                int x=220+(int)(q*245+119*travel-269*f),y=466-(int)(q*43-28*f);
                bot(x,y,3.85,time,q<1);
                sword(x+63-(int)(110*f),y-89-(int)(sin(f*PI)*117),1,.15+.975*travel-4.2*f);
                if(f>.07)barrier(614,301,BLUE);
            }
            case 11->{
                rays(576,310,GOLD,time);sparks(576,310,MINT,50,1);
                for(int i=0;i<6;i++){double a=i*PI/3+q*7;gem(576+(int)(cos(a)*(386-u*2.7+f*271-112*s)),311+(int)(sin(a)*(146-u*.58+f*91-86*s)),42,ORBS[i]);}
                if(f<.44){glow(576,315,80+u,GOLD);gem(576,315,28+(int)(u*.45+s*54),GOLD);}
                else shards(576,310,f,MINT);
            }
            case 12->{
                rays(576,310,MINT,time*3);
                int x=220+(int)(q*335+140*travel-310*f);
                bot(x,452,5,time,q<1);sword(x+77,305,1.25,-1.1+q+1.52*travel-f*3.8);
                for(int j:new int[]{1,-1}){int a=810+(int)(j*(s*117+39));plate(a-35,197+(int)(s*79),70,224,0xf1b181,0x33133c);}
                if(f>.1)barrier(742,297,RED);
                if(s>.1){line(595,425,996,177,9,WHITE);shards(813,284,s,MINT);}
            }
            case 13->{
                if(s<.5)gem(576,307,84,RED);else shards(576,307,s,RED);
                int rad=261-(int)(u*1.49+travel*60),cx=576+(int)(f*268);
                for(int i=0;i<4;i++){
                    double angle=PI*i/2+q*2*PI;
                    int ax=(int)(cos(angle)*rad),ay=(int)(sin(angle)*rad);
                    line(cx+ax,307+ay,cx+ax/2,307+ay/2,14,GOLD);shine(cx+ax,307+ay,25,WHITE);
                }
                if(b>0)glow(cx,307,145,WHITE);
            }
            case 14->{
                bot(355-(int)(f*164),459,5,time,k<.6);
                if(f<.4){poly(MINT,435,175,541,206,535,387,435,467,406,378);
                    poly(0x285599,444,202,519,224,515,377,446,438,425,370);gem(464,299,41,GOLD);}
                else shards(479,318,f,MINT);
                for(int j=0;j<3;j++){int bx=963-4*u+39*j+(int)(s*461-f*273),by=225+j*81;
                    line(bx,by,bx+202,by,29,RED);line(bx,by,bx+202,by,12,GOLD);shine(bx,by,39,WHITE);}
                if(q>.86&&f<.3)sparks(527,304,MINT,46,1.8);
            }
        }
    }
    void sword(int x,int y,double k,double ang){
        AffineTransform old=g.getTransform();g.translate(x,y);g.rotate(ang);g.scale(k,k);
        poly(INK,-19,12,-19,-98,0,-125,19,-98,19,12);
        poly(MINT,-14,11,-14,-97,0,-116,14,-97,14,11);box(-12,-94,10,98,WHITE);
        box(-9,8,18,56,0x8b4437);box(-36,5,72,14,GOLD);gem(0,12,12,RED);g.setTransform(old);
    }
}
