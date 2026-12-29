package vein;
import java.awt.*;
import java.awt.image.BufferedImage;
import static java.lang.Math.*;
import static vein.Machine.Phase.*;
import static vein.World.c;

// Identical coordinates for Swing and Forge. Spectators only see the machine.
final class Dashboard extends Art {
    static final int WIDTH=1680,HEIGHT=1080;
    final Cabinet cabinet=new Cabinet();
    final BufferedImage frame=new BufferedImage(WIDTH,HEIGHT,BufferedImage.TYPE_INT_RGB);
    int mx=-1,my=-1,lastPower=-1,drag,fromX,fromY,initial;
    boolean moved;
    String token="試遊用トークン";
    Runnable finish=()->{};
    Runnable notice;
    private void acceptNotice(){
        Runnable accept=notice;
        notice=null;endDrag();accept.run();
    }
    private void drawNotice(Machine m){
        veil(0,0,WIDTH,HEIGHT,0x020814,204);
        plate(308,245,1064,590,0x429c9c,0x0a1626);
        fade(313,251,1054,126,0x173e49,0x0a1626);
        box(340,246,1000,5,MINT);
        gem(599,330,28,MINT);gem(1081,330,28,MINT);
        text("遊技前のご案内",840,327,46,MINT);
        box(392,391,896,2,0x315364);
        text("持ち玉の数と画面上の玉は連動していません。",840,464,37,WHITE);
        text("抽選の開始時に "+m.unit+" 玉を使用します。",840,544,41,GOLD);
        text("止め打ちは不要ですので、ご安心ください。",840,623,37,WHITE);
        button(650,694,380,91,"OK",MINT);
    }
    boolean over(int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    void hover(int x,int y){mx=x;my=y;cabinet.hover(x,y);}
    final CustomPanel settings=new CustomPanel();
    MeterView meter;boolean sample;
    Hall example;
    PrizeView shop;
    void key(Machine m,int key){
        if(notice!=null){
            if(key==10)acceptNotice();
            else if(key==27)finish.run();
            return;
        }
        if(shop!=null){shop.key(key);return;}
        if(key=='P'&&meter==null&&m.freePlay&&m.menu==0&&!m.checking&&m.view==null&&!m.audio.open&&!m.custom.open){
            endDrag();m.release();shop=new PrizeView(Prizes.demo(),true,()->shop=null);
            shop.ring=()->{if(m.allowAudio&&m.audio.gain(SoundLevels.EFFECTS)>0)Sfx.play(46);};
            return;
        }
        if(meter!=null){
            if(meter.key(key))return;
            if(key=='G')sample=!sample;
            if(key==27||key=='I')meter=null;
            return;
        }
        if(key=='I'&&m.freePlay&&m.hall!=null&&m.menu==0&&!m.checking&&m.view==null&&!m.audio.open&&!m.custom.open){
            endDrag();m.release();meter=new MeterView();sample=false;if(example==null)example=MeterView.sample();return;
        }
        if(m.custom.open&&key==27){m.custom.open=false;return;}
        if(m.audio.open&&(key==27||key=='L')){endDrag();m.audio.close();return;}
        if(key=='L')endDrag();
        if(m.checking){if(key==27)m.ask(false);return;}
        if(key==27&&m.menu==0&&m.view==null){endDrag();m.ask(true);return;}
        cabinet.key(m,key);
    }
    void down(Machine m,int x,int y){
        endDrag();moved=false;lastPower=-1;hover(x,y);
        if(notice!=null){if(over(650,694,380,91))acceptNotice();return;}
        if(shop!=null){shop.click(x-120,y-100);return;}
        if(m.checking){
            if(over(483,694,305,82))m.ask(false);
            else if(over(815,694,382,82))finish.run();
            return;
        }
        if(meter!=null){
            meter.select(x-120,y-100);
            if(y>=885&&x>=1292)meter=null;
            else if(y>=885&&x>=1015)sample=!sample;
            return;
        }
        if(m.freePlay&&over(1505,97,142,36)&&!m.audio.open&&!m.custom.open&&m.menu==0&&m.view==null){key(m,'P');return;}
        if(m.freePlay&&over(1312,33,143,61)&&!m.audio.open&&!m.custom.open&&m.menu==0&&m.view==null){key(m,'I');return;}
        if(m.custom.open&&x>=PANEL){settings.click(m,x,y);return;}
        if(!m.audio.open&&m.menu==0&&m.view==null&&over(1462,34,185,60)){m.command('C');return;}
        if(m.audio.open&&x>=PANEL){soundDown(m);return;}
        if(m.menu==0&&m.view==null){
            if(over(1306,952,350,98)){m.ask(true);return;}
            if(over(1298,790,366,128)&&!m.collecting()){
                drag=1;move(m,x,y);return;
            }
            if(!cabinet.zoom&&hypot(x-1104,y-858)<106&&!m.collecting()&&!m.active().pushable()){
                drag=2;fromX=x;fromY=y;initial=m.board.power;return;
            }
        }
        if(x>=0&&x<Cabinet.CW&&y>=0&&y<HEIGHT)cabinet.click(m,x,y);
    }
    void move(Machine m,int x,int y){
        if(notice!=null)return;
        hover(x,y);
        if(slider>=0){adjust(editing,x);return;}
        if(drag==0||m.checking||m.collecting())return;
        int power;
        if(drag==1)power=(int)round(5+95*(x-1328)/302.);
        else{
            int dx=x-fromX,dy=fromY-y;
            if(!moved&&hypot(dx,dy)<9)return;
            moved=true;power=initial+(int)round((dx+dy)*.37);
        }
        power=max(5,min(100,power));
        if(power!=lastPower){lastPower=power;m.setPower(power);}
    }
    void up(Machine m,int x,int y){
        if(notice!=null)return;
        if(slider>=0){adjust(editing,x);endDrag();return;}
        if(drag!=0)move(m,x,y);
        if(drag==2&&!moved&&!m.checking&&!m.active().pushable()&&!m.collecting())m.trigger();
        drag=0;
    }
    void endDrag(){
        if(editing!=null)editing.save();
        slider=-1;editing=null;drag=0;
    }
    static final int PANEL=1246,START=1292,END=1618;
    static final String[] CHANNEL={"ボイス","効果音","BGM"};
    static final int[] COLOR={MINT,GOLD,BLUE};
    int slider=-1;
    SoundLevels editing;
    int barY(int bus){return 256+187*bus;}
    void adjust(SoundLevels a,int x){
        a.set(slider,(int)round(100.*(x-START)/(END-START)));
    }
    void soundDown(Machine m){
        SoundLevels a=m.audio;
        if(over(1557,43,83,67)||over(1278,945,356,80)){a.close();return;}
        if(over(1278,831,174,79)){m.toggleMute();return;}
        if(over(1460,831,174,79)){a.reset();return;}
        for(int i=0;i<3;i++){
            int y=barY(i);
            if(over(1260,y-39,396,82)){slider=i;editing=a;adjust(a,mx);return;}
            if(over(1522,y-112,116,62)&&m.allowAudio){a.preview(i);return;}
        }
    }
    void soundPanel(SoundLevels a){
        veil(PANEL-13,23,435,1048,INK,205);
        plate(PANEL,15,420,1050,0x377f88,0x0c1829);
        fade(PANEL+6,21,408,111,0x1b4050,0x0c1829);
        box(PANEL+10,17,400,4,MINT);
        int[] bars={17,34,51,29,13};
        for(int k=0;k<5;k++){
            int h=bars[k];
            box(1278+10*k,77-h/2,6,h,MINT);
        }
        label("音量設定",1349,77,36,WHITE,false);
        button(1557,43,83,67,"×",GRAY);
        for(int i=0;i<3;i++){
            int y=barY(i),v=a.get(i),col=a.muted||v==0?GRAY:COLOR[i];
            plate(1266,y-128,380,174,0x294359,0x12243a);
            label(CHANNEL[i],1286,y-81,29,WHITE,false);
            text(v+"%",1452,y-81,28,col);
            boolean active=!a.muted&&v!=0;
            int tint=active?col:GRAY;
            plate(1522,y-112,108,62,tint,blend(tint,INK,over(1522,y-112,108,62)?.53:.83));
            text(active?"試聴":"消音",1576,y-81,23,tint);
            int k=START+(END-START)*v/100;
            box(START,y-6,END-START,12,0x3d566f);box(START,y-6,k-START,12,col);
            for(int tick=0;tick<=4;tick++)box(START+(END-START)*tick/4-1,y+13,2,7,0x65809a);
            g.setColor(c(INK));g.fillOval(k-20,y-20,40,40);
            g.setColor(c(slider==i?WHITE:col));g.fillOval(k-16,y-16,32,32);
            g.setColor(c(INK));g.fillOval(k-6,y-6,12,12);
        }
        text(Sfx.broken?"音声出力を確認してください":a.muted?"すべての音を消音中":"玉の音は効果音に含まれます",1456,718,23,a.muted||Sfx.broken?GOLD:WHITE);
        text(a.saveFailed?"保存できないため今回のみ有効":"ドラッグで調整  /  自動保存",1456,768,21,a.saveFailed?RED:GRAY);
        button(1278,831,174,79,a.muted?"消音解除":"全消音",a.muted?GOLD:BLUE);
        button(1460,831,174,79,"初期値",GRAY);
        button(1278,945,356,80,"閉じる   [ Esc ]",MINT);
    }

    static String signed(long n){return (n>0?"+":"")+n;}
    void row(String name,String amount,int y,int col){
        label(name,1320,y,24,GRAY,false);
        int size=27;
        while(size>13&&g.getFontMetrics(face(amount,size)).stringWidth(amount)>191)size--;
        label(amount,1638-g.getFontMetrics(face(amount,size)).stringWidth(amount),y,size,col,false);
    }
    void button(int x,int y,int w,int h,String str,int col){
        boolean on=over(x,y,w,h);
        plate(x,y,w,h,on?WHITE:col,blend(col,INK,on?.49:.74));
        text(str,x+w/2,y+h/2,30,on?WHITE:col);
    }
    void account(Machine m){
        int x=1294;
        fade(x,15,372,1050,0x162d41,0x070f1d);
        box(x,15,372,5,MINT);
        if(m.freePlay&&m.menu==0&&m.view==null){
            plate(1312,34,137,60,GOLD,over(1312,34,137,60)?0x796127:0x382e1e);
            text("データ  I",1380,63,24,GOLD);
        }else label(m.remote==null?"無料試遊":"遊技データ",1320,62,27,WHITE,false);
        if(m.view==null&&m.menu==0){
            plate(1462,34,185,60,MINT,over(1462,34,185,60)?0x226675:0x103646);
            text("カスタム  C",1555,63,25,MINT);
        }
        else text("試演",1592,61,20,MINT);
        String currency=m.freePlay?"試遊  /  設定 "+m.setting:token;
        g.setFont(face(currency,21));
        while(currency.length()>3&&g.getFontMetrics().stringWidth(currency)>(m.remote==null?224:300))currency="…"+currency.substring(2);
        label(currency,1320,112,19,GRAY,false);
        if(m.freePlay&&m.menu==0&&m.view==null){
            plate(1505,97,142,36,0x927538,0x372b17);text("景品  P",1576,115,20,GOLD);
        }
        box(1319,138,320,2,0x37536a);
        label("持ち玉",1320,177,26,MINT,false);
        String spins="現在 "+m.gapText()+" 回転";
        int fs=25;
        while(fs>14&&g.getFontMetrics(face(spins,fs)).stringWidth(spins)>213)fs--;
        label(spins,1638-g.getFontMetrics(face(spins,fs)).stringWidth(spins),177,fs,GOLD,false);
        text(m.heldBalls+" 玉",1479,240,m.heldBalls>99999?48:61,WHITE);
        if(m.collecting())text("今回の払出 ＋"+m.bonusPaid+" 玉を加算済み",1480,283,19,GOLD);
        else text("発射無料  /  始動受付時に引き落とし",1480,283,18,GRAY);
        row("差玉",signed(m.difference())+" 玉",319,m.difference()<0?0xff9378:MINT);
        row(m.multi?"所持合計":"所持トークン",m.amount(m.multi?m.total:m.balance),365,WHITE);
        row(m.exactOnly?"使用可能":"累計投入",m.exactOnly?m.physical(m.balance):m.amount(m.invested),408,WHITE);
        box(1319,436,320,2,0x37536a);
        String next=m.heldBalls>=m.unit?"持ち玉 "+m.unit+" 玉":m.noRoom?"釣りの空き不足":m.funded()?m.price():m.exactOnly?"指定額面不足":"残高不足";
        row(m.sealed()?"始動口":"次の始動",m.sealed()?"閉鎖中":next,471,m.sealed()?GOLD:m.funded()?MINT:RED);
        text("1 回転   "+m.unit+" 玉 ＝ "+m.price(),1479,517,m.multi?17:22,GRAY);
        plate(1310,552,340,207,0x94723b,0x251f1c);
        text(m.remote==null?"試遊の精算額":"精算で戻る枚数",1480,584,24,GOLD);
        text((m.unknown()?"最低 ":"")+m.physical(m.refund),1480,636,m.multi?Math.min(31,426/(m.physical(m.refund).length()+3)):36,WHITE);
        text(m.multi?"通常 "+m.refund+" 相当":"玉の交換 "+((long)m.returnUnits()*m.stake)+" 枚 ＋ 返金 "+m.tokenReserved()+" 枚",1480,690,m.multi?19:21,GOLD);
        text(m.uncredited()>0?"残り "+m.uncredited()+" 玉も交換対象":m.uncertain()?"昇格分は決着後に表示":m.unknown()?"進行中の当たりは別途加算":
             m.pending>0?"保留 "+m.pending/m.stake+" 回分は精算時に返却":"未消化の保留なし",1480,731,19,GRAY);
        int v=m.collecting()?75:drag>0&&lastPower>0?lastPower:m.board.power;
        row("発射強度",m.collecting()?"右打ち中":v+" %",802,BLUE);
        int knob=1328+(v-5)*302/95;
        box(1328,850,302,12,0x384c69);box(1328,850,knob-1328,12,MINT);
        box(1550,842,3,27,GOLD);
        g.setColor(c(INK));g.fillOval(knob-20,836,40,40);
        g.setColor(c(drag>0?GOLD:WHITE));g.fillOval(knob-15,841,30,30);
        text("弱      ←  ドラッグ  →      強",1480,904,23,GRAY);
        button(1310,954,340,92,m.remote==null?"試遊を終了":"精算して終了",GOLD);
        if(m.menu!=0||m.view!=null)veil(1294,15,372,1050,INK,146);
    }
    void receipt(Machine m){
        veil(0,0,WIDTH,HEIGHT,0x020611,200);
        plate(420,134,840,718,0x39838f,0x0c172a);
        text(m.remote==null?"試遊の精算":"精算の確認",840,183,35,MINT);
        text((m.unknown()?"最低 ":"")+m.physical(m.refund),840,248,m.multi?35:52,GOLD);
        text(m.remote==null?"試遊用のため、実際のアイテムは増減しません":(m.multi?"通常 "+m.refund+" 相当   /   ":"")+"満杯時の未受取分は /deepveinclaim",840,311,23,WHITE);
        box(480,340,720,2,0x324962);
        text("持ち玉 "+m.heldBalls+" 玉 ＋ 保留の玉 "+m.bankReserved+" 玉 ＋ 未払 "+m.uncredited()+" 玉",840,383,25,WHITE);
        text("玉の交換 "+m.amount((long)m.returnUnits()*m.stake)+" ＋ 保留の返金 "+m.amount(m.tokenReserved()),840,435,m.multi?22:26,GOLD);
        text("未消化  通常 "+(m.parked.size()+(m.high()?0:m.stock.size()))+" 回   /   ST "+(m.high()?m.stock.size():0)+" 回      "+m.unit+" 玉 ＝ "+m.price(),840,484,22,GRAY);
        box(480,518,720,2,0x324962);
        text("投入 "+m.amount(m.invested)+"    /    収支 "+(m.unknown()?"最低 ":"")+signed(m.refund-m.invested)+(m.multi?" 相当":" 枚"),840,562,m.multi?22:29,WHITE);
        text(m.uncertain()?"表示は3R分まで。途中精算でも昇格当選分は加算します":m.unknown()?"進行中の回転が当たりなら、その分も加算します":
             m.uncredited()>0?"残りのラウンド分も含めて精算します":"終了すると残りの ST は引き継がれません",840,631,23,GOLD);
        button(483,694,305,82,"遊技に戻る",BLUE);
        button(815,694,382,82,m.remote==null?"試遊を終了":"精算を確定",GOLD);
        text(m.remote==null?"Esc で戻る":"Esc で戻る    /    60秒後に自動精算",840,806,20,GRAY);
    }
    BufferedImage render(Machine root){
        root.refresh();
        g=frame.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        box(0,0,WIDTH,HEIGHT,0x040910);
        g.drawImage(cabinet.render(root),0,0,null);
        account(root);
        if(root.active().phase==BLACKOUT&&!root.checking)box(1280,0,400,1080,0x030610);
        if(root.checking)receipt(root);
        else if(root.audio.open)soundPanel(root.audio);
        else if(root.custom.open)settings.render(this,root);
        if(shop!=null){
            veil(0,0,WIDTH,HEIGHT,0x020612,220);
            g.drawImage(shop.render(),120,100,null);
        }
        if(meter!=null){
            veil(0,0,WIDTH,HEIGHT,0x020612,220);
            g.drawImage(meter.render(sample?example:root.hall,sample,true),120,100,null);
        }
        if(notice!=null)drawNotice(root);
        g.dispose();return frame;
    }
}
