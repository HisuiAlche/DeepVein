package vein;

import java.awt.*;
import java.awt.image.BufferedImage;
import static java.lang.Math.*;
import static vein.Machine.Phase.*;
import static vein.World.c;

final class Cabinet extends Art {
    static final int CW=1280,CH=1080,X=296,Y=211,LW=688,LH=362;
    static final int TEAL=0x27e5d0,BRASS=0xe7a942,DARK=0x121527;
    final Show lcd=new Show();
    final BufferedImage frame=new BufferedImage(CW,CH,BufferedImage.TYPE_INT_RGB);
    final BufferedImage base=new BufferedImage(CW,CH,BufferedImage.TYPE_INT_RGB);
    final BufferedImage steel=new BufferedImage(24,24,BufferedImage.TYPE_INT_ARGB);
    boolean zoom;
    int mx=-1,my=-1;
    double time;
    Cabinet(){
        g=base.createGraphics();quality();metal();g.dispose();
        g=steel.createGraphics();quality();
        disc(12,13,10,0x030819);disc(12,11,9,WHITE);
        g.setPaint(new RadialGradientPaint(10,8,13,new float[]{0,.32f,.59f,.81f,1},new Color[]{Color.WHITE,c(0xb4d6ea),c(0x405577),c(0x19233a),Color.WHITE}));
        g.fillOval(4,3,16,16);disc(9,7,3,WHITE);g.dispose();
    }
    void quality(){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
    void disc(int x,int y,int r,int col){g.setColor(c(col));g.fillOval(x-r,y-r,2*r,2*r);}
    void bevel(int x,int y,int w,int h,int metal){
        plate(x,y,w,h,0x040817,blend(metal,INK,.62));
        plate(x+3,y+3,w-6,h-6,metal,blend(metal,WHITE,.35));
        plate(x+7,y+7,w-14,h-14,blend(metal,INK,.35),DARK);
    }
    void metal(){
        fade(0,0,CW,CH,0x242743,0x090a14);
        bevel(3,3,1274,1074,0x627690);
        bevel(15,14,1250,957,BRASS);
        fade(37,34,1206,910,0x17152c,0x071229);
        java.util.Random seed=new java.util.Random(90);
        for(int y=33;y<938;y+=24)for(int x=39;x<1237;x+=24){
            int b=blend(0x111627,0x365480,seed.nextDouble()*.42);
            box(x,y,23,23,b);box(x,y,23,2,blend(b,0x997cc5,.10));
            if(seed.nextInt(7)==0)for(int j=0;j<3;j++)box(x+seed.nextInt(17),y+seed.nextInt(17),6,6,seed.nextBoolean()?0x215264:0x404263);
        }
        for(int side=0;side<2;side++){
            var old=g.getTransform();if(side==1){g.translate(CW,0);g.scale(-1,1);}
            poly(0x101125,30,30,488,30,402,136,211,198,85,242,85,635,30,747);
            poly(0x94724a,29,29,476,29,375,128,150,157,29,326);
            poly(0x3b2b46,33,33,462,33,373,119,145,151,33,310);
            for(int j=0;j<5;j++){
                int x=63+62*j,y=65+(int)(45*pow(1-j/5.,2));
                crystal(x,y,36,j%2==0?0x1cdfc9:0x3591fd);
            }
            poly(0x070c1a,35,618,454,926,35,938);
            for(int j=0;j<4;j++){
                int x=55+j*74,y=688+j*54;
                poly(0x6d4931,x,y,x+58,y+42,x+58,925,x,925);
                poly(0x22223b,x+5,y+10,x+53,y+44,x+53,920,x+5,920);
                crystal(x+31,y+76,32,side==0?0x24cbbb:0xee4465);
            }
            for(int j=0;j<5;j++){
                int yy=242+j*88;
                poly(0x794a32,25,yy,76,yy-28,76,yy+24,25,yy+59);
                poly(0xfebb60,26,yy,73,yy-25,73,yy-19,26,yy+7);
                poly(0x2e2335,26,yy+10,71,yy-17,71,yy+19,26,yy+49);
            }
            g.setTransform(old);
        }
        bevel(280,195,720,394,BRASS);
        plate(290,205,700,374,0x48527c,0x060b19);
        for(var e:Playfield.rails){
            line(e.x(),e.y(),e.u(),e.v(),10,0x050a15);
            line(e.x(),e.y(),e.u(),e.v(),6,0x8e98af);
            line(e.x(),e.y()-2,e.u(),e.v()-2,2,0xffedbe);
        }
        // Brass inlays follow the staggered runs. Gaps remain dark.
        for(int side:new int[]{-1,1}){
            int x=640+side*426;
            for(int[] pair:new int[][]{{0,674,80,704},{116,714,212,744},{246,751,326,771}}){
                int ax=x-side*pair[0],bx=x-side*pair[2];
                line(ax,pair[1],bx,pair[3],11,0x483220);
                line(ax,pair[1],bx,pair[3],3,0x92613a);
            }
        }
        for(var p:Playfield.pins){
            int x=p.x(),y=p.y(),r=p.radius();
            disc(x+1,y+3,r+2,0x020716);disc(x,y,r+1,0xba6339);disc(x,y,r,0xf2bc62);
            disc(x-1,y-1,r/2,0xfff3ce);
            if(r>5){disc(x,y,r-2,0x412749);shine(x,y,r-2,TEAL);}
        }
        for(int x:new int[]{43,1237})for(int y:new int[]{44,190,665,935,1034}){
            disc(x,y,10,0x080a18);disc(x,y,7,0xd49f53);line(x-3,y+3,x+3,y-3,3,0x4e3629);
        }
        bevel(23,959,1234,106,0x64819d);
        bevel(523,909,234,47,BRASS);
        text("O   U   T",640,935,19,GRAY);
        bevel(349,889,164,49,0x647e99);bevel(767,889,164,49,0x647e99);
        // Brass launch guide
        line(63,216,63,819,9,INK);line(63,216,63,819,2,0xaba7a6);
    }
    void crystal(int x,int y,int r,int col){
        var a=g.getTransform();g.translate(x,y);g.scale(r/40.,r/40.);
        poly(0x080e19,-32,-13,0,-49,32,-13,24,20,0,48,-24,20);
        poly(0xffcd77,-30,-13,0,-46,30,-13,22,20,0,45,-22,20);
        poly(blend(col,INK,.65),-26,-12,0,-41,26,-12,18,17,0,40,-18,17);
        poly(col,-26,-12,-4,-22,13,8,0,40,-18,17);
        poly(blend(col,WHITE,.65),-26,-12,0,-41,-4,-22);
        poly(blend(col,WHITE,.43),-4,-22,0,-41,26,-12,13,8);
        poly(blend(col,INK,.33),-4,-22,13,8,0,40);
        poly(blend(col,WHITE,.33),-26,-12,-4,-22,-13,6);
        line(-3,-22,13,8,2,WHITE);shine(-10,-20,7,WHITE);g.setTransform(a);
    }
    void lamp(int x,int y,int r,int col,double intensity){
        int hot=blend(0x26314b,col,intensity);
        disc(x,y,r+3,0x040918);disc(x,y,r+1,blend(BRASS,INK,.47));disc(x,y,r,hot);
        disc(x-r/4,y-r/4,max(2,r/2),blend(hot,WHITE,intensity*.8));
        if(intensity>.78){glow(x,y,r*3,col);disc(x,y,r/3+1,WHITE);}
    }
    int rainbow(double q){return Color.HSBtoRGB((float)q,.8f,1)&0xffffff;}
    void crown(int y,int col,double travel,boolean jackpot,boolean active,Machine m){
        if(travel>0){
            for(int s:new int[]{-1,1}){
                int x=640+s*206;
                line(x,93,x,y,26,INK);line(x,93,x,y,17,0x60677e);
                line(x-4,93,x-4,y,3,WHITE);
                for(int j=140;j<y;j+=25)box(x-10,j,20,6,0xc1934c);
            }
        }
        var tx=g.getTransform();
        g.translate(640,y);g.scale(1+travel*.15,1+travel*.15);
        for(int side:new int[]{1,-1}){
            var prior=g.getTransform();g.scale(side,1);
            g.rotate(-.08*travel);
            for(int j=0;j<3;j++){
                int x=190-j*20,u=-38+j*29;
                poly(INK,x,u,x+189,u-41,x+126,u+21,x+12,u+47);
                poly(0xffde85,x,u+4,x+178,u-35,x+118,u+17,x+14,u+43);
                poly(0x654432,x+7,u+9,x+165,u-27,x+110,u+16,x+14,u+39);
                poly(blend(col,INK,.3*j),x+12,u+12,x+156,u-23,x+102,u+11,x+25,u+30);
            }
            for(int j=0;j<3;j++)lamp(247+j*26,-2-j*7,8,col,active?.70+.3*cos(time*16+j):.33);
            crystal(224,0,46,col);g.setTransform(prior);
        }
        poly(INK,-214,-45,-153,-69,153,-69,214,-45,201,39,129,67,-129,67,-201,39);
        poly(0xffe79f,-208,-42,-152,-63,152,-63,208,-42,196,35,124,61,-124,61,-196,35);
        poly(0xae6025,-203,-38,-149,-58,149,-58,203,-38,190,32,121,56,-121,56,-190,32);
        poly(0x11132a,-195,-33,-146,-53,146,-53,195,-33,181,28,118,51,-118,51,-181,28);
        for(int i=0;i<15;i++)box(-126+i*17,-50,13,4,jackpot?rainbow(time+i*.06):col);
        glow(0,0,104,col);
        splash(Lang.get("board.deep_vein"),0,-7,69,0xffc346);
        text("D E E P    V E I N",0,38,16,blend(col,WHITE,.4));
        for(int i=-3;i<=3;i++){
            int slot=i==0?6:i<0?3+i:6-i;
            int x=58*i,y0=-64+abs(i)*7;
            boolean lit=slot<Journal.lit(m);
            int c=lit?Chapters.ORE[slot]:0x263449;
            if(Journal.seventh(m)&&m.age>=360+120*abs(i))c=rainbow(time*.83+i*.11);
            if(lit)glow(x,y0,33,c);
            if(slot==6&&m.chain==6){
                double t=.5+.5*sin(time*5);
                c=blend(c,GOLD,.25*t);glow(x,y0,23+(int)(18*t),GOLD);
            }
            crystal(x,y0,i==0?23:17,c);
        }
        if(travel>.4)for(int i=-2;i<=2;i++)shine(i*89,32+(i%2)*62,11+(int)(9*sin(time*17+i)),WHITE);
        g.setTransform(tx);
    }
    void handle(Machine m,Playfield b){
        int x=1104,y=858;
        glow(x,y,116,m.pushable()?RED:BRASS);
        int strength=m.collecting()?100:b.power;
        for(int j=0;j<28;j++){
            double a=PI*(.75+1.5*j/27.);
            int u=(int)(cos(a)*99),v=(int)(sin(a)*99);
            line(x+u,y+v,x+(int)(u*.92),y+(int)(v*.92),5,j*100<=strength*27?GOLD:0x455070);
        }
        disc(x,y,88,INK);disc(x,y,84,0xfce5ae);disc(x,y,79,0x8b5523);disc(x,y,73,DARK);
        double a=PI*(.75+1.5*strength/100.);
        line(x,y,x+(int)(cos(a)*73),y+(int)(sin(a)*73),10,WHITE);
        int col=m.pushable()?0xf52336:0xe78c18;
        g.setPaint(new GradientPaint(x,y-60,c(blend(col,WHITE,.36)),x,y+65,c(blend(col,INK,.48))));g.fillOval(x-62,y-62,124,124);
        text(m.collecting()||m.phase==AIM?Lang.get("board.aim_right"):m.pushable()?"PUSH":m.paying()?Lang.get("board.ready"):m.auto?Lang.get("board.stop"):Lang.get("board.fire"),x,y-8,31,WHITE);
        text(m.paying()&&!m.pushable()?Lang.get("board.auto"):m.pushable()?Lang.get("board.click"):b.power+"%",x,y+25,19,WHITE);
    }
    void startPocket(Playfield b,Machine m){
        int mid=Playfield.CENTER,top=Playfield.HINGE_Y,half=Playfield.PIVOT;
        bevel(mid-half-3,top,2*half+6,Playfield.FOOT-top+3,b.gate>0?WHITE:BRASS);
        box(mid-half+6,top,2*half-12,10,INK);
        text(m.sealed()?Lang.get("board.shut"):Lang.get("board.start"),mid,top+25,16,m.sealed()?GRAY:b.gate>0?WHITE:GOLD);
        for(int side=-1;side<=1;side+=2){
            int x=Playfield.hinge(side),len=Playfield.ARM,r=Playfield.HALF_WIDTH;
            var save=g.getTransform();
            g.translate(x,top);
            g.rotate(side*b.angle());
            // Local geometry stays rigid, from the pin at (0,0) to the lamp at (0,-len).
            g.setColor(c(INK));g.fillRoundRect(-r-1,-len-r-1,2*r+2,len+2*r+2,12,12);
            g.setColor(c(BRASS));g.fillRoundRect(-r,-len-r,2*r,len+2*r,10,10);
            box(-r+2,6-len,2*r-4,len-11,blend(0x266497,MINT,b.wings));
            box(-r+2,6-len,2,len-12,0xfff4d2);
            lamp(0,-len,r-2,MINT,b.wings*.78+.22);
            g.setTransform(save);
            int hub=Playfield.HUB;
            disc(x,top,hub+1,INK);disc(x,top,hub,BRASS);disc(x,top,hub-2,0x422914);
            disc(x,top,3,0xffdf9a);line(x-1,top+1,x+1,top-1,1,INK);
        }
        if(m.sealed()){
            for(int side=-1;side<=1;side+=2){
                int y=Playfield.LID_TOP,u=mid+side*Playfield.LID_SPAN,v=Playfield.LID_BOTTOM;
                line(mid,y,u,v,10,INK);line(mid,y,u,v,6,0xb35133);
                for(int i=0;i<4;i++)line(mid+side*(5+12*i),y-1+5*i,mid+side*(8+12*i),y+5+5*i,3,GOLD);
            }
        }
    }
    void hardware(Playfield b,Machine m){
        for(var wheel:b.wheels){
            int x=wheel.x,y=wheel.y,color=x<640?TEAL:0xff7853;
            var saved=g.getTransform();
            g.translate(x,y);g.rotate(wheel.angle);
            for(int i=0;i<4;i++){
                g.rotate(PI/2);
                poly(INK,7,-8,42,-9,47,1,41,9,7,6);
                poly(BRASS,9,-6,41,-7,45,1,40,7,9,4);
                poly(color,11,-4,39,-5,41,1,38,5,11,2);
                line(17,-2,34,-3,2,WHITE);
            }
            g.setTransform(saved);disc(x,y,16,INK);disc(x,y,13,GOLD);disc(x,y,10,0x313649);
            shine(x,y,8,WHITE);
            int sx=x<640?105:1168;
            lamp(sx,601,7,TEAL,b.timer>0?1:.34);
        }
        int accent=m.collecting()?GOLD:0x577185;
        boolean open=m.collecting()&&b.open();
        if(open){
            glow(1094,526,120,0xf68922);
            for(int j=0;j<3;j++){
                int y=434+25*j;
                int c=sin(time*14-j*1.6)>0?WHITE:GOLD;
                line(1060,y,1094,y+16,6,c);line(1094,y+16,1128,y,6,c);
            }
        }
        int mouth=Playfield.MOUTH_LEFT,width=Playfield.MOUTH_RIGHT-mouth;
        bevel(mouth-7,522,width+14,56,accent);
        if(open){
            box(mouth,526,width,18,0x030811);
            box(mouth,526,width,3,0xff642f);
            text(Lang.get("board.bonus_gate"),1094,558,21,b.prizeGlow>0?WHITE:GOLD);
        }else{
            for(int j=0;j<4;j++)box(mouth,532+j*9,width,5,0x22334a);
            text(m.collecting()?Lang.get("board.next_round"):Lang.get("board.bonus_gate"),1094,548,20,m.collecting()?GOLD:GRAY);
        }
        if(b.prizeGlow>0){
            shine(1021,535,15,WHITE);splash("+15",1094,488,30,GOLD);
        }
    }
    void wash(Machine m){
        double alpha=m.phase==WIN?Drop.travel(WIN,m.age):1;
        var save=g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive((float)(.29*alpha)));
        for(int j=0;j<80;j++)box(j*16,0,16,CH,rainbow(j/80.+time*.64));
        g.setComposite(save);
        for(int j=0;j<64;j++){
            int u=j*20,v=j*17,c=rainbow(j/64.+time*.96);
            box(u,3,20,10,c);box(u,CH-13,20,10,c);
            box(3,v,10,17,c);box(CW-13,v,10,17,c);
            if(j%4==0)shine(u,155+(int)(53*sin(j+time*6)),16,WHITE);
        }
    }
    void hover(int x,int y){
        mx=x;my=y;lcd.mx=(x-64);lcd.my=y-180;
    }
    boolean focus(Machine root){return zoom||root.menu!=0;}
    void key(Machine m,int key){
        if(key=='F'&&m.menu==0){zoom=!zoom;return;}
        if(key==32||key==10)m.trigger();else m.command(key);
    }
    void click(Machine m,int x,int y){
        hover(x,y);
        if(m.menu==0&&m.active().pushable()&&
            (zoom?(x>=64&&x<1216&&y>=180&&y<788):(x>=X&&x<X+LW&&y>=Y&&y<Y+LH))){
            m.trigger();return;
        }
        if(focus(m)){
            if(x>=64&&x<1216&&y>=180&&y<900){
                if(m.menu==0&&y<788)return;
                else lcd.click(m,x-64,y-180);
            }else if(m.menu!=0)m.command(27);else zoom=false;
            return;
        }
        if(y>=962&&y<1067){
            for(int i=0;i<6;i++)if(x>=64+Show.BX[i]&&x<64+Show.BX[i]+Show.BW[i]){
                key(m,Show.KEYS[i]);return;
            }
        }else if(x>=61&&x<333&&y>=846&&y<951){zoom=true;}
        else if(hypot(x-1104,y-858)<=106)m.trigger();
    }
    BufferedImage render(Machine root){
        Machine m=root.active();Playfield b=root.activeBoard();
        time=m.clock;g=frame.createGraphics();quality();
        g.drawImage(base,0,0,null);
        if(!focus(root)){lcd.mx=mx-64;lcd.my=my-962+610;}
        BufferedImage screen=lcd.render(root);
        g.drawImage(screen,X,Y,X+LW,Y+LH,0,0,W,606,null);
        double travel=Drop.travel(m.phase,m.age);
        boolean burst=m.phase==STRIKE&&m.age>=Drop.impact(STRIKE);
        boolean win=burst||m.phase==WIN||m.phase==BONUS||m.phase==ENTER||m.phase==PROMOTE||m.phase==ANNOUNCE&&m.grade()==2;
        boolean hot=win||m.phase==BRANCH||m.pushable();
        int col=win?rainbow(time*.66):m.phase==BRANCH?(m.run.route()>=8?RED:TEAL):m.pushable()?RED:
            m.phase==SPIN||m.phase==REPEAT?lcd.tierColor(m.repeat+1,0):TEAL;
        if(m.custom.pulse>0){col=0xff143c;hot=true;}
        for(int i=0;i<2;i++){
            for(int j=0;j<21;j++){
                double a=.5+.5*cos(j*.56-(hot?16:4)*time);
                int tint=win?rainbow(j*.045+time*.6):col;
                lamp(i==0?41:1239,214+j*20,7,tint,hot?.6+.4*a:.22+.66*a);
            }
            for(int j=0;j<11;j++){
                int x=i==0?104+j*28:1176-j*28;
                lamp(x,631+j*21,7,win?rainbow(time+j*.06):col,.5+.48*sin(time*(hot?14:4)-j*.72));
            }
        }
        for(int j=0;j<28;j++){
            int x=308+j*24;
            box(x,581,20,6,win?rainbow(j*.04-time):blend(col,INK,(.5+.5*cos(time*8+j*.74))*.76));
        }
        hardware(b,m);
        startPocket(b,m);
        if(b.gate>0){glow(640,827,72,GOLD);shine(640,805,22,WHITE);}
        for(var ball:b.live){
            int x=(int)ball.x,y=(int)ball.y;
            if(ball.age>ball.release)line(x,y,x-(int)(ball.vx*.023),y-(int)(ball.vy*.023),5,0x6089ae);
            g.drawImage(steel,x-12,y-12,null);
        }
        if(hot){
            for(int side:new int[]{-1,1})for(int j=0;j<5;j++){
                int x=side<0?63+62*j:CW-63-62*j,y=65+(int)(45*pow(1-j/5.,2));
                int tint=win?rainbow(time*.66+j*.12):col;
                glow(x,y,55,tint);crystal(x,y,36,tint);
                shine(x-10,y-15,11+(int)(9*sin(time*17-j*1.7)),WHITE);
            }
        }
        if(m.custom.pulse>0){
            int v=m.custom.pulse;
            for(int side:new int[]{-1,1}){
                int yy=140+(int)(630*(v%560)/560.);
                int xx=640+side*586;
                glow(xx,yy,143,0xff1237);shine(xx,yy,31,WHITE);
                for(int k=0;k<4;k++)crystal(640+side*(360+64*k),80,32,0xff2340);
            }
        }
        if(burst||m.phase==WIN&&!m.compare&&m.age<Drop.RISE)wash(m);
        if(m.compare)travel=0;
        if(m.collecting()||m.phase==AIM){
            int head=(int)(time*2*240)%240;
            for(int j=0;j<14;j++){
                int x=1010+(j%7)*25,y=170+(j/7)*16;
                box(x,y,20,7,(head/34)==j%7?WHITE:GOLD);
            }
        }
        crown(103+(int)(travel*280),col,travel,win,hot,m);
        boolean right=m.collecting()||m.phase==BONUS;
        text(right?Lang.get("board.hits")+m.paidCount:Lang.get("board.fired")+b.shots,436,913,20,WHITE);
        text(right?Lang.get("board.missed")+m.missed:Lang.get("board.starts")+b.entries,843,913,20,TEAL);

        bevel(64,848,256,92,0x61819a);text(Lang.get("board.zoom_f"),192,877,23,WHITE);
        text(Lang.get("board.power_on_right"),192,911,19,BLUE);
        handle(m,b);
        CustomPanel.star(this,1192,152,m.custom.lit,time);
        g.drawImage(screen,64,962,1216,1066,0,608,W,712,null);
        if(m.phase==PAUSE)veil(0,0,CW,CH,0, (int)(m.p()*68));
        if(m.phase==BLACKOUT){
            veil(0,0,CW,CH,0,252);
            g.drawImage(screen,X,Y,X+LW,Y+LH,0,0,W,606,null);
        }
        if(focus(root)){
            veil(0,0,CW,CH,INK,213);bevel(52,168,1176,744,BRASS);g.drawImage(screen,64,180,null);
            if(root.menu==0&&travel>0)crown(88+(int)(travel*366),col,travel,win,hot,m);
            text(root.menu!=0?Lang.get("board.esc_back"):Lang.get("board.f_board"),640,958,26,WHITE);
        }
        g.dispose();return frame;
    }
}
