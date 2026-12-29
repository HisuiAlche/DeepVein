package vein;

import java.util.*;
import static vein.Machine.Phase.*;

final class Machine {
    static final String[] STAGES={"風車の草原","夕暮れの港","水晶洞窟","溶岩鉱山","月影の遺跡","天空の城塞","星脈回廊"};
    static final String[] TITLES={"原石を砕け","宝を釣り上げろ","剣をクラフトせよ","トロッコ大跳躍","水路の封印","灼熱の鍛冶場","廃坑からの脱出","雷塔の攻防","星の鍵を揃えろ","空中要塞を撃て","深淵の番人","星核覚醒","一閃・星斬り","閃光の一撃","最終防衛線"};
    static final String[] QUEST={"最後の一撃で鉱脈を開け！","竿がしなった瞬間を狙え！","素材を揃えて光の剣を作れ！","崩れた線路を飛び越えろ！","３つの水門を開放せよ！","星鉄の剣を鍛え上げろ！","溶岩が迫る！ 出口まで走れ！","落雷を避けて避雷針を起動！","３つの鍵で宝物庫を開け！","魔導砲で浮遊島の中枢を貫け！","巨兵の胸のコアを破壊せよ！","すべての鉱脈をひとつに！","闇を切り裂け！","光の中心に照準を合わせろ！","最後の盾で星脈を守れ！"};
    static final String[] CUES={"","ランタン予告","地層振動","流星群","鉱脈フラッシュ","黄金のツルハシ","虹色の亀裂"};
    static final String[] COLORS={"石炭","鉄","エメラルド","紅玉","金","虹晶"};
    static final int[] RANK={1,1,2,2,2,3,3,3,4,4,4,5,3,4,4};
    static final int[] MAP={2,1,0,3,1,3,2,5,4,5,4,6,6,6,6};
    static final int ST=12, HIGH=9;
    static final int[] SPEEDS={1,2,4};
    enum Phase { IDLE,SHIFT,PRE,SPIN,REPEAT,REACH,PAUSE,BRANCH,TITLE,ACTION,CUT,PUSH,BLACKOUT,DECIDE,SETTLE,MISS,REVIVE,STRIKE,WIN,ROUND,BONUS,ENTER,EXIT,RETURN,ANNOUNCE,AIM,DUEL,SWING,CHANCE,IMPACT,PROMOTE,DEFEAT }
    record Ticket(boolean hit,boolean rush,int route,int cue,int color,int repeats,int digit,boolean revive,boolean rushIn,boolean upgrade,boolean cut,int stage,int seed,PromotionDraw prize) {
        Ticket(boolean hit,boolean rush,int route,int cue,int color,int repeats,int digit,boolean revive,boolean rushIn,boolean upgrade,boolean cut,int stage,int seed){
            this(hit,rush,route,cue,color,repeats,digit,revive,rushIn,upgrade,cut,stage,seed,null);
        }
    }
    final SplittableRandom awards;
    int bowlPercent=Rules.bowlPercent;
    Kroon bowl;
    boolean mineral;
    final Kroon.Ball orb=new Kroon.Ball();
    void position(){
        if(bowl!=null)bowl.sample(orb,phase==IMPACT?age*5/7:phase==PROMOTE||phase==DEFEAT?bowl.end:0);
    }
    boolean rolling(){return mineral&&phase==IMPACT;}
    boolean bowlScene(){return mineral&&contest();}
    int rollingSound(){
        if(!rolling()||checking||menu!=0)return 0;
        position();return orb.z<-.02?0:1+(int)Math.round((orb.x+1)*100)+((int)Math.min(255,orb.speed*30)<<8);
    }
    record Beat(Phase phase,int ms) {}
    Rules.Ledger ledger;
    int stake,setting=3,unit=Rules.UNIT;
    long balance,total;
    boolean multi,exactOnly,noRoom;
    String price(){return multi?"×"+stake+"チップ1枚":stake+" 枚";}
    String physical(long n){return multi?"×"+stake+"チップ "+(n/stake)+" 枚":n+" 枚";}
    String amount(long n){return multi?n+" 相当":n+" 枚";}
    java.util.function.IntConsumer remote;
    final Random rnd, presentation;
    final Mina mina;
    final Journal journal;
    final Album album=new Album();
    boolean battle,late,big;
    int enemy;
    // Show a small fraction of non-seven upgrades as three rounds first.
    // P(true 3R) / 9 is both the win mass and the loss mass. Thus the
    // displayed 3R pool has 20% battles and 50% of those lead to round 4.
    static final double NON_SEVEN=.8*8/9, UP=NON_SEVEN*(.13+.87*.52)*.38, THREE=NON_SEVEN-UP;
    void plan(){
        battle=late=big=mineral=false;enemy=0;bowl=null;
        if(run.prize()!=null){
            var prize=run.prize();battle=prize.challenge();big=prize.big();
            late=battle&&run.upgrade();bowl=prize.bowl();mineral=bowl!=null;
            if(battle&&!mineral)enemy=presentation.nextInt(3);
            return;
        }
        // Hand-authored legacy showcases and fixture tickets only.
        if(!run.hit()||run.rush()||run.digit()==7)return;
        late=run.upgrade()&&!demo&&presentation.nextDouble()<THREE/(9*UP);
        battle=late||(!run.upgrade()&&!demo&&presentation.nextInt(9)==0);
        big=late?(run.route()==11||presentation.nextBoolean()):run.rushIn();
        if(battle)enemy=presentation.nextInt(3);
    }
    boolean earlySeven(){return run.upgrade()&&!late;}
    int grade(){return target==100?2:big?1:0;}
    boolean pushable(){return phase==PUSH||phase==CHANCE;}
    boolean contest(){return switch(phase){case DUEL,SWING,CHANCE,IMPACT,PROMOTE,DEFEAT->true;default->false;};}
    boolean paying(){return phase==WIN||phase==ANNOUNCE||phase==AIM||collecting()||contest();}
    boolean uncertain(){return paying()&&target==30&&phase!=DEFEAT;}
    void intro(){
        beat(ANNOUNCE,2700);beat(AIM,2200);beat(ROUND,1200);
        if(battle){
            if(mineral){
                beat(DUEL,2740);beat(CHANCE,2800);beat(IMPACT,bowl.end*7/5);
            }else{beat(DUEL,1820);beat(SWING,1070);beat(CHANCE,2450);beat(IMPACT,740);}
            if(late){beat(PROMOTE,mineral?2560:2200);beat(ANNOUNCE,2700);beat(AIM,2200);beat(ROUND,1200);}
            else beat(DEFEAT,mineral?1660:2250);
        }
        beat(BONUS,1750);
        if(run.rushIn())beat(ENTER,1880);
    }
    Playfield board,exhibit;
    void mount(){board=new Playfield(System.nanoTime());}
    boolean playing(){return menu==0&&(active().busy()||auto||board!=null&&!board.live.isEmpty());}
    boolean checking;
    int heldBalls,bankReserved;long invested,pending,refund;
    int currentPaid(){return paying()?bonusPaid:0;}
    int uncredited(){return paying()?target*PER_BALL-currentPaid():0;}
    long tokenReserved(){return pending-(long)bankReserved/unit*stake;}
    int returnUnits(){return (heldBalls+bankReserved+uncredited())/unit;}
    int chapter(){return paidCount/PER_ROUND;}
    private static final int[] INTRO={0,8,2,1,3,4,5,6,7,9};
    int page(){
        int k=chapter();
        if(k==0)return 0;
        if(journal.episode==1)return INTRO[Math.min(9,k)];
        if(k==target/PER_ROUND-1)return 9;
        if(k==8)return 8;
        return 1+(stage+k-1)%STAGES.length;
    }
    int pageTime,missed;
    void guide(){
        pageTime=0;
        if(speed!=0)return;
        if(journal.episode<2)sound(49+page());
        else{
            int i=journal.cue(chapter()+1);
            if(i>=0)sound(Mina.FIRST+i);
        }
    }
    void refresh(){
        if(ledger==null)return;
        heldBalls=ledger.held;bankReserved=ledger.fromBank;invested=ledger.invested;
        pending=ledger.reserved;
        refund=ledger.refund()+((heldBalls%unit+uncredited())/unit)*(long)stake;
    }
    boolean unknown(){
        if(paying())return uncertain();
        return busy()&&!(phase==SHIFT&&spins==0)&&switch(phase){
            case WIN,ROUND,ANNOUNCE,AIM,PROMOTE,BONUS,ENTER,EXIT,RETURN->false;
            default->true;
        };
    }
    int difference(){return balls-spins*unit;}
    boolean funded(){return stake==0||heldBalls>=unit||balance>=stake;}
    boolean freePlay;
    int voiceTest=-1;
    boolean canSet(){
        return freePlay&&remote==null&&menu==2&&!checking&&view==null&&!busy()&&!high()
                &&stock.isEmpty()&&parked.isEmpty()&&!auto&&(board==null||board.live.isEmpty());
    }
    void practiceSetting(int value){
        if(canSet()&&value>=1&&value<=Rules.ODDS.length)setting=value;
    }
    void testLine(){
        if(!freePlay||remote!=null||menu!=2||checking||audio.gain(SoundLevels.VOICE)==0)return;
        voiceTest=(voiceTest+1)%56;
        sound(49+voiceTest);
    }
    Hall hall;
    int remoteGap;
    int currentGap(){return hall!=null?hall.todayGap():remoteGap;}
    String gapText(){return Hall.display(currentGap());}
    void practice(int credit){
        hall=new Hall();hall.days=BusinessDays.local();
        freePlay=true;
        stake=1;balance=credit;
        ledger=new Rules.Ledger(1,n->{if(balance<n)return false;balance-=n;return true;},n->balance+=n);
        refresh();
    }
    void ask(boolean state){
        if(remote!=null){remote.accept(state?Wire.ASK:Wire.RESUME);return;}
        release();checking=state;refresh();
    }
    void setPower(int power){
        if(checking||collecting()||board==null||view!=null||menu!=0)return;
        power=Math.max(5,Math.min(100,power));
        board.power=power;
        if(remote!=null)remote.accept(Wire.POWER+power);
    }
    void trigger(){
        if(checking)return;
        if(menu==3){album.key(this,10);return;}
        if(menu!=0){choose(selection);return;}
        if(active().pushable()){
            if(remote!=null)remote.accept(Wire.PUSH_ONLY);else active().fire();
            return;
        }
        if(view!=null||paying())return;
        if(remote!=null){remote.accept(32);return;}
        if(board==null){fire();return;}
        if(!auto&&!funded())return;
        auto=!auto;if(auto)board.launch(this);
    }
    Playfield activeBoard(){
        if(view==null)return board;
        if(exhibit==null)exhibit=new Playfield();
        return exhibit;
    }
    void release(){auto=false;if(remote!=null)remote.accept(Wire.STOP_FIRE);}

    final Deque<Ticket> parked=new ArrayDeque<>();
    int alert;
    final Custom custom=new Custom();
    final Random styling;
    void client(UUID id){
        journal.client(id);
        custom.load(java.nio.file.Path.of(System.getProperty("user.home"),".deepvein","custom",id+".txt"));
    }
    int galleryMode,seq;
    SoundLevels audio=new SoundLevels();
    boolean compare;
    boolean failed(){return !run.hit||run.revive;}
    int middle(){return failed()?run.digit%9+1:run.digit;}
    int right(){return run.route==-2?(run.digit+3)%9+1:run.digit;}
    int music(){
        if(phase==IDLE&&!auto)return -1;
        if(Journal.seventh(this)&&age<1450)return -1;
        if(rolling())return age<1750?1:-1;
        if(phase==ROUND&&journal.episode==5)return 3;
        return switch(phase){
            case PAUSE,STRIKE,PUSH,CHANCE,IMPACT,DEFEAT,BLACKOUT,MISS,REVIVE,EXIT->-1;
            case RETURN->demo?-1:high()?2:-1;
            case DECIDE->failed()?-1:p()>=.27?2:-1;
            case SETTLE->run.route==-2?(high()?2:0):failed()?-1:2;
            case REACH,BRANCH,TITLE,ACTION,CUT,DUEL,SWING->1;
            case WIN,ROUND,ANNOUNCE,AIM,PROMOTE,BONUS,ENTER->2;
            default->high()?2:0;
        };
    }
    void ambience(){if(allowAudio)Sfx.sync(this);}

    java.util.function.IntConsumer fx;
    int visible(Ticket q,int pos){
        return custom.level(q,pos);
    }
    int target,paidCount;
    boolean collecting(){return phase==ROUND;}
    boolean sealed(){return phase==STRIKE||paying()||phase==BONUS||phase==BLACKOUT;}
    int capacity(){
        if((phase==RETURN&&run.rush&&!high())||phase==EXIT||(phase==MISS&&run!=null&&run.rush&&left==0))return 0;
        if(!high())return 4;
        int future=left-(busy()&&phase!=MISS&&phase!=RETURN&&phase!=ENTER?1:0);
        return Math.min(4,Math.max(0,future));
    }
    final Deque<Ticket> stock=new ArrayDeque<>();
    final Deque<Beat> film=new ArrayDeque<>();
    Ticket run;
    Phase phase=IDLE;
    int stage,prior,age,span=1,spins,wins,balls,left,chain,speed,menu,selection,repeat,steps,presses,flash,bonusPaid;
    int[] digits={3,7,5};
    boolean auto,demo,pressed,allowAudio;
    double clock,carry;
    int[] seen=new int[TITLES.length];
    String last="発射で始動  •  変動中も保留を追加できます";
    Machine(long seed){styling=new Random(seed^0x415a555245L);awards=new SplittableRandom(seed^0xb016fb410d6c2a31L);journal=new Journal(seed);mina=new Mina(seed);rnd=new Random(seed);presentation=new Random(seed^0x46554e445645494eL);}
    boolean busy(){return phase!=IDLE;}
    boolean high(){return left>0;}
    double p(){return Math.min(1.0,age/(double)span);}
    int rand(int n){return rnd.nextInt(n);}
    boolean chance(int n){return rand(100)<n;}
    void sound(int id){if(phase==BLACKOUT&&id!=39)return;
        if((phase==PAUSE||phase==STRIKE)&&id>=40&&id<=42)return;if(fx!=null)fx.accept(id);
        playLocal(id);
    }
    void playLocal(int id){
        if(allowAudio&&!checking&&audio.gain(Sfx.speech(id)?SoundLevels.VOICE:SoundLevels.EFFECTS)>0)Sfx.play(id);
    }
    Ticket draw(){
        boolean st=high(), hit=rand(st?HIGH:Rules.ODDS[setting-1])==0;
        boolean reach=hit||chance(st?38:29);
        int route=-2, k=rand(100);
        if(reach){
            int group=hit?(k<3?-1:k<14?0:k<47?1:k<87?2:3):(k<37?-1:k<72?0:k<95?1:2);
            route=switch(group){case 0->rand(4);case 1->4+rand(4);case 2->8+rand(3);case 3->11;default->-1;};
        }
        if(st&&reach)route=left==1?14:12+rand(2);
        if(!st&&route>=0&&route<11&&chance(59)){
            int lo=route<4?0:route<8?4:8,hi=route<4?4:route<8?8:11;
            for(int i=lo;i<hi;i++)if(MAP[i]==stage)route=i;
        }
        int color=hit?(chance(7)?5:chance(32)?4:chance(65)?3:rand(3)):
                  route>=8?2+rand(3):route>=4?1+rand(3):route>=0?rand(3):chance(14)?1:0;
        int cue=hit&&chance(6)?6:route>=8?3+rand(3):route>=4?2+rand(3):reach?rand(4):chance(18)?1:0;
        int reps=st||route<0?0:route>=8?(chance(70)?2:1):route>=4?rand(3):rand(2);
        int n=hit&&chance(20)?7:1+rand(9);
        PromotionDraw prize=hit&&!st&&n!=7?PromotionDraw.choose(route==11,awards,bowlPercent):null;
        boolean enter=st||n==7||(prize!=null&&prize.rush());
        boolean up=prize!=null&&prize.upgrade();
        int target=-1;
        if(!st&&(steps>=9||chance(14)))target=(stage+1+rand(5))%6;
        Ticket base=new Ticket(hit,st,route,cue,color,reps,n,hit&&route>=0&&chance(16),enter,up,route>=8||route>=0&&chance(hit?76:23),target,rand(50),prize);
        // Reuse the presentation seed. Never redraw a ticket or change its award.
        if(!st&&hit&&route>=4&&base.seed()<4)
            return new Ticket(true,false,route,cue,color,3,n,false,enter,up,true,target,base.seed(),prize);
        return base;
    }
    void queue(){
        if(demo||stock.size()>=capacity())return;
        if(ledger!=null&&!ledger.reserve(high())){release();return;}
        Ticket t=draw(); stock.add(t);
        custom.register(this,t,Custom.choose(t,custom.flags,styling));
    }
    void fire(){
        if(menu>0){choose(selection);return;}
        if(phase==CHANCE){
            if(!pressed){pressed=true;presses++;flash=135;advance();}
            return;
        }
        if(phase==PUSH){if(!pressed&&p()<.91){pressed=true;presses++;flash=145;sound(14);
                if(!failed())advance();else if(age<span-350)age=span-350;}return;}
        if(demo)return;
        queue(); if(!busy())start();
    }
    void start(){
        if(stock.isEmpty())return;
        run=stock.removeFirst();if(ledger!=null)ledger.start(run);spins++;steps++;
        if(hall!=null)hall.begin(run.rush(),unit);
        if(!stock.isEmpty()&&visible(stock.peekFirst(),0)>visible(stock.peekFirst(),1)){
            alert=950;sound(4);
        }
        compose();
    }
    void beat(Phase f,int ms){film.add(new Beat(f,ms));}
    void compose(){
        repeat=presses=bonusPaid=target=paidCount=0;pressed=false;
        plan();custom.start(this);mina.plan(this);
        int r=run.route; boolean st=run.rush;
        if(run.stage>=0&&run.stage!=stage)beat(SHIFT,1630);
        if(run.cue>0)beat(PRE,st?850:1420);
        for(int i=0;i<=run.repeats;i++){beat(SPIN,st?870:1480);if(i<run.repeats)beat(REPEAT,1130+190*i);}
        if(r!=-2)beat(REACH,st?930:1520);
        if(r>=0){
            if(r>=12){beat(TITLE,1100);}else if(r>=4){beat(PAUSE,860);beat(BRANCH,1500);beat(TITLE,1560);}
            else beat(TITLE,1400);
            beat(ACTION,r>=12?1640:r<4?2400:r<8?3400:4150);
            if(run.cut&&r<12)beat(CUT,1200);
            if(r==14)beat(PUSH,1550);else if(r<12&&(r>=4||run.cut))beat(PUSH,2200);
            if(!st&&r>=4&&run.hit&&!run.revive&&(run.repeats==3||run.seed==4))beat(BLACKOUT,1140);
            if(failed())beat(DECIDE,st?2180:2650);
        }
        if(failed())beat(SETTLE,r==-2?(st?390:620):r==-1?1630:1280);
        if(failed())beat(MISS,run.revive?1490:r==-2?(st?550:930):1750);
        if(run.revive)beat(REVIVE,2390);
        if(run.hit){
            beat(STRIKE,Drop.REVEAL);beat(WIN,earlySeven()?3300:2540);intro();}
        else if(st&&left==1)beat(EXIT,2200);
        if(r!=-2||run.hit||st&&left==1)beat(RETURN,610);
        advance();
    }
    static final int PER_BALL=15,PER_ROUND=10;
    boolean accepts(){return collecting()&&paidCount<target;}
    void award(){
        if(!accepts())return;
        paidCount++;bonusPaid+=PER_BALL;
        if(!demo){if(ledger!=null)ledger.credit();balls+=PER_BALL;if(hall!=null)hall.credit(PER_BALL);}
        sound(paidCount%PER_ROUND==0?46:45);
        if(paidCount==target){
            if(!demo&&!(late&&paidCount==30))last="大当り  +"+bonusPaid+"玉   "+(run.rushIn?"星脈RUSH":"通常へ");
            advance();
        }else if(paidCount%PER_ROUND==0)guide();
    }
    void advance(){
        if(film.isEmpty()){
            phase=IDLE;age=0;span=1;seq++;mina.reveal=0;mina.advance(10000);
            if(demo&&!stock.isEmpty()){run=stock.removeFirst();compose();return;}
            if(demo){demo=false;stage=prior;run=null;last="試演終了  •  本編に戻りました";return;}
            if(!stock.isEmpty())start();
            return;
        }
        Beat b=film.removeFirst();phase=b.phase;span=b.ms;age=0;seq++;
        int n=run.digit;
        switch(phase){
            case SHIFT -> {steps=0;sound(3);}
            case PRE -> {if(!custom.quiet)sound(run.cue>=4?5:7);}
            case BRANCH -> {sound(43);sound(47);}
            case CUT ->sound(12);
            case REVIVE ->sound(19);
            case SPIN -> sound(!run.rush&&repeat==0?35:8);
            case REPEAT -> {repeat++; sound(35+repeat);}
            case REACH -> sound(4);
            case TITLE -> {if(!demo)seen[run.route]++;sound(3);}
            case PUSH -> sound(13);
            case BLACKOUT -> sound(39);
            case DECIDE -> sound(15);
            case MISS -> {
                digits=new int[]{n,middle(),right()};
                if(!run.revive&&!demo){if(run.rush)left--;last=(run.route>=0?TITLES[run.route]+"  /  ":run.route==-1?"ノーマルリーチ  /  ":"")+"ハズレ";}
                if(run.route!=-2)sound(1);else sound(16);
            }
            case STRIKE -> {sound(43);sound(48);}
            case WIN -> {
                digits=new int[]{n,n,n};
                if(!demo)wins++;
                if(!demo||journal.preview){
                    chain=run.rush?chain+1:1;
                    journal.award(this);
                }
                if(Journal.seventh(this))span=Journal.GATE_MS;
                target=late?30:Rules.rounds(run)*PER_ROUND;
                if(chain==7)sound(Sfx.HUSH);else sound(6);
            }
            case ANNOUNCE -> {
                if(earlySeven()||paidCount==30)digits=new int[]{7,7,7};
                if(speed==0)sound(59+grade());
                else sound(grade()==2?20:4);
            }
            case AIM -> {sound(23);if(speed==0)sound(62);}
            case DUEL -> sound(10);
            case SWING -> sound(11);
            case CHANCE -> {pressed=false;sound(13);}
            case IMPACT -> {pressed=true;sound(14);}
            case PROMOTE -> {target=100;digits=new int[]{7,7,7};sound(48);sound(20);}
            case DEFEAT -> sound(1);
            case ROUND -> {
                if(paidCount==0)missed=0;
                guide();
            }
            case BONUS -> {if(ledger!=null)ledger.settle();sound(22);}
            case ENTER -> {if(!demo){if(!run.rush){parked.addAll(stock);stock.clear();}left=ST;stage=6;steps=0;}sound(23);}
            case RETURN -> {if(!high()&&!demo||journal.preview&&!run.hit()){chain=0;journal.episode=0;}}
            case EXIT -> {if(!demo){stock.addAll(parked);parked.clear();stage=0;steps=0;last="星脈RUSH 終了  •  "+chain+"連";}sound(1);}
            default -> {}
        }
        position();mina.enter(this);custom.phase(this);
        if(!demo&&hall!=null)hall.phase(this);
    }
    void tick(double ms){
        if(menu!=0)return;
        carry+=ms*SPEEDS[speed];int delta=(int)carry;carry-=delta;
        custom.pulse=Math.max(0,custom.pulse-delta);clock+=delta/1000.;alert=Math.max(0,alert-delta);flash=Math.max(0,flash-delta);
        if(board==null&&auto&&!demo&&phase!=EXIT&&phase!=ENTER){if(stock.size()<4)queue();if(!busy())start();}
        while(delta>0&&busy()){
            if(collecting()){mina.advance(delta);pageTime+=delta;age=(age+delta)%span;break;}
            int prev=age,dt=Math.min(delta,span-age);delta-=dt;age+=dt;mina.advance(dt);mina.beforePush(this,prev);
            if((phase==BRANCH||phase==STRIKE)&&prev<Drop.impact(phase)&&age>=Drop.impact(phase))sound(44);
            if(phase==SHIFT&&age>=span/2)stage=run.stage;
            if(phase==ACTION&&prev*4/span!=age*4/span&&age<span)sound(24+run.route%5);
            if(phase==DECIDE&&prev<span*.25&&age>=span*.25)sound(failed()?17:18);
            if(phase==REVIVE&&prev<span*.61&&age>=span*.61)sound(20);
            if(phase==SETTLE){
                if(run.route!=-2){
                    if(prev<span*.13&&age>=span*.13)sound(32);
                    if(prev<span*.34&&age>=span*.34)sound(33);
                    if(prev<span*.56&&age>=span*.56)sound(34);
                }
                if(prev<span*.8&&age>=span*.8)sound(31);
            }
            if(phase==PUSH&&!pressed&&prev<span*.91&&age>=span*.91){
                pressed=true;sound(14);if(!failed()){advance();continue;}
            }
            if(rolling()){
                position();
                int lip=bowl.firstLip*7/5,fall=bowl.drop*7/5;
                if(prev<lip&&age>=lip)sound(Sfx.LATCH);
                if(prev<fall&&age>=fall)sound(30);
            }
            if(Journal.seventh(this)){
                if(prev<360&&age>=360)sound(Sfx.LATCH);
                if(prev<1090&&age>=1090)sound(6);
            }
            if(phase==WIN&&earlySeven()&&prev<2150&&age>=2150)sound(20);
            if(phase==SPIN&&prev<span*.46&&age>=span*.46)sound(29);
            if(phase==SPIN&&prev<span*.78&&age>=span*.78){sound(30);mina.stop(this);}
            if(age>=span)advance();
        }
    }
    void preview(int r,boolean win,boolean revival,int special){
        menu=0;demo=true;prior=stage;
        int n=special==2?7:1+rand(6);
        run=new Ticket(win,special==2,r,special==3?6:r>=8?5:r>=4?4:2,special==3?5:r>=8?4:3,
                r<0||special==2?0:r>=8?2:1,n,revival,true,special==1||revival&&n!=7,r>=4||special==1,r>=0?MAP[r]:stage,rand(24));
        if(special==2){stage=6;left=r==14?1:7;chain=2;}
        compose();
    }
    // The demo can suspend the live machine, including its pre-drawn tickets.
    Machine view;
    void customDemo(int i){
        if(remote!=null||i<0||i>5||view!=null)return;
        custom.open=false;menu=0;exhibit=null;
        var v=view=new Machine(135+i);v.audio=audio;v.fx=fx;v.allowAudio=allowAudio;
        v.demo=true;v.stage=v.prior=0;
        int cue=i==5?1:0,notice=new int[]{Custom.WARN,0,Custom.LAMP,Custom.MINA,Custom.RARE,0}[i];
        int flags=(1<<i)|(i==2&&(!custom.on(Custom.LAMP)||custom.on(Custom.BELL))?Custom.BELL:0);
        var t=new Ticket(i!=5,false,i==5?-2:-1,cue,i==1?4:0,0,5,false,false,false,false,-1,6);
        v.stock.add(t);
        v.custom.sample=i;
        v.custom.register(v,t,new Custom.Plan(flags,notice,t.color(),i==5));
        if(i==1){
            // The current spin finishes while the pre-read ore is visible.
            v.run=new Ticket(false,false,-2,0,0,0,1,false,false,false,false,-1,0);
            v.beat(SPIN,1480);v.beat(SETTLE,620);v.beat(MISS,1750);v.advance();
        }else{v.run=v.stock.removeFirst();v.compose();}
    }
    void bowlDemo(int i){
        if(remote!=null||i<0||i>=4)return;
        menu=0;exhibit=null;
        var v=view=new Machine(740+i);v.audio=audio;v.fx=fx;v.allowAudio=allowAudio;
        v.demo=true;v.prior=v.stage=2;v.chain=1;v.journal.preview=true;
        v.bowl=new Kroon(new long[]{6,8,3,1}[i]);v.mineral=v.battle=true;v.late=v.bowl.won();v.big=i==1||i==2;
        v.run=new Ticket(true,false,6,0,2,0,5,false,v.big||v.late,v.late,false,-1,21);
        v.target=30;v.paidCount=29;v.bonusPaid=435;v.journal.episode=1;
        v.intro();v.beat(RETURN,610);
        while(v.film.peekFirst().phase()!=ROUND)v.film.removeFirst();
        v.speed=1;v.advance();v.speed=0;
    }
    void showcase(int pos){
        menu=0;exhibit=null;
        view=new Machine(83127+pos);view.stage=stage;view.fx=fx;view.allowAudio=allowAudio;view.audio=audio;
        if(pos>=27&&pos<27+Mina.DEMOS.length){view.mina.demo(view,pos-27);}
        else if(pos<12){view.preview(pos,true,false,0);}
        else {
            switch(pos){
                case 12->view.preview(-1,false,false,0);
                case 13->view.preview(6,false,false,0);
                case 14->view.preview(10,true,true,1);
                case 15->view.preview(8,true,false,3);
                case 16->view.preview(12,true,false,2);
                case 17->view.preview(5,true,false,1);
                case 18->view.preview(13,true,false,2);
                case 19->view.preview(14,false,false,2);
                case 20->view.preview(14,true,true,2);
                case 22,26->{
                    view.demo=true;view.prior=stage;
                    view.run=new Ticket(true,false,5,0,2,0,5,false,pos==26,false,false,-1,15);view.big=pos==26;
                    view.beat(REACH,1250);view.beat(PAUSE,860);view.beat(BRANCH,1500);
                    view.beat(TITLE,1250);view.beat(ACTION,2150);view.beat(PUSH,2200);
                    view.beat(STRIKE,Drop.REVEAL);view.beat(WIN,2540);view.intro();view.beat(RETURN,610);view.advance();
                }
                case 23,24,25->{
                    view.demo=true;view.prior=stage;
                    boolean win=pos==23,st=pos!=24;
                    view.run=new Ticket(true,false,5,0,2,0,5,false,st,win,false,-1,15);
                    view.battle=true;view.big=pos==25;view.late=win;view.enemy=pos==23?2:pos-24;
                    view.target=30;view.paidCount=26;view.bonusPaid=390;
                    view.intro();view.beat(RETURN,610);
                    while(view.film.peekFirst().phase()!=ROUND)view.film.removeFirst();
                    view.advance();
                }
                case 21->{
                    view.demo=true;view.prior=stage;
                    view.run=new Ticket(true,false,10,0,1,3,7,false,true,false,true,-1,0);
                    view.compose();
                }
            }
        }
        view.speed=pos>=27?0:speed;
    }
    void compare(int r,boolean hit){
        menu=0;exhibit=null;view=new Machine(9623+r);
        view.allowAudio=allowAudio;view.audio=audio;view.speed=speed;view.fx=fx;
        view.stage=MAP[r];view.demo=true;view.compare=true;
        if(r>=12){view.left=r==14?1:5;view.chain=2;}
        view.run=new Ticket(hit,r>=12,r,0,2,0,5,false,r>=12,false,false,-1,13);
        view.beat(TITLE,1170);view.beat(ACTION,2550);view.beat(DECIDE,2650);view.beat(SETTLE,1280);
        view.beat(hit?WIN:MISS,2350);view.beat(RETURN,600);view.advance();
    }
    Machine active(){return view==null?this:view;}
    void update(double dt){
        if(menu==3){album.time+=dt*.001;return;}
        if(menu!=0||checking)return;
        refresh();
        if(!funded())auto=false;
        if(board!=null||view!=null&&view.collecting()){
            boolean test=view!=null;
            Machine source=active();
            activeBoard().step(dt*.001*SPEEDS[source.speed],test||auto||source.collecting(),source);
        }
        if(view!=null){view.tick(dt);if(!view.busy())view=null;}
        else tick(dt);
        refresh();
        if(!funded())auto=false;
    }
    void open(int page){custom.open=false;release();menu=page;selection=0;}
    void choose(int pos){
        if(menu==1){if(galleryMode==3)showcase(27+pos);else if(galleryMode>0)compare(pos,galleryMode==1);else showcase(pos);}
        else if(menu==2){
            if(pos<6){
                if(high()||busy()||view!=null)return;
                if(pos!=stage){run=new Ticket(false,false,-2,0,0,0,1,false,false,false,false,pos,0);beat(SHIFT,1350);advance();}
                menu=0;
            }else if(pos==6){menu=0;audio.close();custom.open=true;}
            else if(pos==7)toggleMute();
            else if(pos==8)menu=0;
        }
    }
    void toggleMute(){audio.toggle();if(!audio.muted)playLocal(0);}
    void command(int key){
        if(checking)return;
        if(key=='C'&&(menu==0||menu==2)&&view==null){
            audio.close();custom.open=!custom.open;menu=0;return;
        }
        if(custom.open){
            if(key==27){custom.open=false;return;}
            if(key>='1'&&key<='6'){custom.change(this,key-'1');return;}
            if(key=='0'){custom.change(this,6);return;}
            if(key=='L'||key=='S'||key=='D'||key=='G')custom.open=false;
        }
        if(key=='L'){if(audio.open)audio.close();else audio.open=true;return;}
        if(menu==3){album.key(this,key);return;}
        if(remote!=null&&key!='M'&&key!='B'&&key!='V'){
            if(key==32||key==10)trigger();else if(key=='A'||key==37||key==39)remote.accept(key);
            return;
        }
        if(board!=null&&menu==0&&view==null&&!collecting()&&(key==37||key==39)){
            board.power=Math.max(5,Math.min(100,board.power+(key==37?-5:5)));return;
        }
        if(key=='M'){toggleMute();return;}
        if((key=='B'&&menu!=1)||key=='V'){
            audio.cycle(key=='B'?SoundLevels.MUSIC:SoundLevels.EFFECTS);return;
        }
        if(key=='X'){if(view!=null&&(view.mina.forced>=0||view.journal.preview))return;speed=(speed+1)%3;if(view!=null)view.speed=speed;return;}
        if(key==27){if(menu!=0)menu=0;else if(view!=null)view=null;return;}
        if((key=='G'||key=='Y'||key=='H'||key=='K')&&remote==null){
            if(key=='G')album.open(this);
            else if(menu==1)Journal.demo(this,key=='K'?10:7,key!='H',key!='K');
            return;
        }
        if(key=='D'||key=='S'){int page=key=='D'?1:2;open(menu==page?0:page);return;}
        if(menu>0){
            if(menu==1&&"ZQWE".indexOf(key)>=0){bowlDemo("ZQWE".indexOf(key));return;}
            if(menu==2&&key>='1'&&key<='6'){practiceSetting(key-'0');return;}
            if(menu==2&&key=='P'){testLine();return;}
            if(menu==1&&galleryMode==0&&key>='2'&&key<='9'){Journal.demo(this,key-'0',true,false);return;}
            if(menu==1&&key=='F'){album.festival(this);return;}
            if(menu==1&&key=='N'){galleryMode=3;selection=0;return;}
            if(menu==1&&galleryMode==3&&key>='1'&&key<='9'){showcase(27+key-'1');return;}
            if(menu==1&&(key=='U'||key=='I'||key=='O')){showcase(key=='U'?23:key=='I'?24:25);return;}
            if(menu==1&&key=='R'){showcase(21);return;}
            if(menu==1&&key=='B'){showcase(26);return;}
            if(menu==1&&key=='T'){showcase(22);return;}
            if(menu==1&&(key=='C'||key==9)){galleryMode=(galleryMode+1)%4;selection=0;return;}
            int size=menu==1?(galleryMode==0?21:galleryMode==3?9:15):9;
            int off=switch(key){case 37->-1;case 38->-3;case 39->1;case 40->3;default->0;};
            selection=Math.floorMod(selection+off,size);
            if(key==32||key==10)choose(selection);
            return;
        }
        if(key=='A'){if(view!=null)view=null;else if(auto||funded())auto=!auto;return;}
        if(key==32||key==10){
            if(board!=null&&view==null&&!pushable())trigger();
            else active().fire();
        }
    }
}
