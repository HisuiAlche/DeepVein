package vein;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.function.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;
import static vein.Prizes.*;

final class PrizeView extends Art {
    static final int WIDTH=1440,HEIGHT=880;
    final BufferedImage frame=new BufferedImage(WIDTH,HEIGHT,BufferedImage.TYPE_INT_RGB);
    static final BufferedImage[] ART=load();
    static BufferedImage[] load(){
        var a=new BufferedImage[4];
        for(int i=0;i<4;i++)try(var in=PrizeView.class.getResourceAsStream("/vein/gift"+i+".png")){
            a[i]=ImageIO.read(in);
        }catch(Exception ex){throw new IllegalStateException("Missing gift "+i,ex);}
        return a;
    }
    final boolean trial;
    State state;
    IntConsumer submit;
    Runnable exit,ring=()->{};
    int page,index=-1,result;
    long success;
    boolean waiting,dirty=true;
    PrizeView(State value,boolean trial,Runnable close){
        state=value;this.trial=trial;exit=close;
        if(trial)submit=i->update(state.demoTake(i),i,state.check(i));
    }
    void update(State value,int i,int code){
        state=value;index=i;result=code;waiting=false;dirty=true;
        if(result==OK){success=System.nanoTime();ring.run();}
    }
    int pages(){return max(1,(state.offers().size()+2)/3);}
    void back(){if(waiting)return;if(index<0)exit.run();else{index=-1;dirty=true;}}
    void select(int n){
        if(waiting||index>=0||n<0||n>=state.size())return;
        index=n;result=state.check(n);if(result==OK)result=0;dirty=true;
    }
    void confirm(){
        if(waiting||index<0)return;
        if(result!=0){back();return;}
        waiting=true;dirty=true;submit.accept(index);
    }
    void change(int dir){if(index<0){page=Math.floorMod(page+dir,pages());dirty=true;}}
    void key(int k){
        if(k==27||k=='P')back();
        else if(k==10)confirm();
        else if(k==37||k==39)change(k==37?-1:1);
        else if(k>='1'&&k<='6')select(k<='3'?k-'1':k-'1'+page*3);
    }
    void click(int x,int y){
        if(waiting)return;
        if(index>=0){
            if(y>=553&&y<635){
                if(result==0&&x>=368&&x<=686)back();
                else if(result==0&&x>=711&&x<=1073||result!=0&&x>=511&&x<=929)confirm();
            }
            return;
        }
        if(x>=1190&&x<1388&&y>=786&&y<850){exit.run();return;}
        if(y>=545&&y<602&&pages()>1){
            if(x>=1116&&x<1200)change(-1);
            if(x>=1303&&x<1390)change(1);
        }
        for(int i=0;i<3;i++)if(x>=50+455*i&&x<480+455*i){
            if(y>=192&&y<=521)select(i);
            if(y>=616&&y<=753)select(3+page*3+i);
        }
    }
    void fit(String str,int x,int y,int size,int width,int color,boolean centered){
        int w=g.getFontMetrics(face(str,size)).stringWidth(str);
        size=max(17,min(size,size*width/max(1,w)));
        var fm=g.getFontMetrics(face(str,size));
        if(fm.stringWidth(str)>width){
            while(str.length()>1&&fm.stringWidth(str+"…")>width)str=str.substring(0,str.length()-1);
            str+="…";
        }
        label(str,x,y,size,color,centered);
    }
    void card(int i){
        int x=50+455*i,cx=x+215;
        int code=state.check(i);boolean locked=code==LOCKED,ready=code==OK;
        int col=locked?GRAY:ready?GOLD:MINT;
        plate(x,192,430,329,ready?0xbe8d44:0x33536c,0x0c1b30);
        fade(x+5,198,420,229,0x132d44,0x081526);
        for(int n=0;n<22;n++)box(x+18+(n*83)%392,209+(n*61)%181,3,3,0x37607b);
        glow(cx,310,135,ready?GOLD:BLUE);
        g.drawImage(ART[i],cx-100,207,200,200,null);
        if(locked)veil(cx-100,207,200,200,INK,110);
        plate(x+15,207,89,44,col,0x0a1827);text(GOAL[i]+Lang.get("album.wins"),x+59,229,23,col);
        text(Lang.local(NAME[i]),cx,436,29,WHITE);
        plate(x+18,464,394,43,ready?GOLD:0x34556d,ready?0x593918:0x102b38);
        text(code==DISABLED?Lang.get("trade.paused"):locked?Lang.get("trade.need")+Lang.units(GOAL[i]-state.best(),"trade.more_win","trade.more_wins"):ready?Lang.get("trade.free_claim"):Lang.get("trade.claimed"),cx,485,23,col);
    }
    BufferedImage render(){return renderAt((System.nanoTime()-success)*1e-9);}
    BufferedImage renderAt(double t){
        dirty=false;g=frame.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        box(0,0,WIDTH,HEIGHT,INK);plate(4,4,1432,872,0xbf9b50,0x081626);
        fade(9,9,1422,105,0x16374c,0x0a1c30);
        for(int i=0;i<7;i++)poly(0x214760,440+i*46,11,464+i*46,11,410+i*46,113,386+i*46,113);
        gem(79,61,35,MINT);label(Lang.get("trade.star_vein_exchange"),135,60,Lang.ja()?39:32,GOLD,false);
        if(trial){plate(493,34,230,52,BLUE,0x12334a);text(Lang.get("trade.demo"),608,60,27,WHITE);}
        fit(trial?Lang.local(state.currency()):Lang.currency(state.currency()),905,60,25,314,GRAY,true);
        plate(1084,28,303,65,0x368d94,0x071727);
        fit((state.multi()?Lang.get("trade.available"):Lang.get("trade.total"))+Lang.cost(state,state.balance()),1235,60,31,277,MINT,true);
        box(9,115,1422,3,0x297e82);
        label(Lang.get("trade.win_streaks"),51,155,32,WHITE,false);
        label(Lang.get("trade.claim_each_prize_once"),306,157,23,GRAY,false);
        fit(Lang.get("trade.best")+Lang.units(state.best(),"unit.win","trade.wins"),1219,154,28,333,GOLD,true);
        for(int i=0;i<3;i++)card(i);
        label(state.multi()?Lang.get("trade.chip_trade"):Lang.get("trade.trade_tokens"),51,571,32,WHITE,false);
        label(state.multi()?Lang.get("trade.base_chips_only_if_change"):Lang.get("trade.choose_a_prize_to_see"),306,573,23,GRAY,false);
        if(pages()>1){
            for(int x:new int[]{1116,1303}){plate(x,545,84,56,BLUE,0x123550);text(x==1116?"◀":"▶",x+42,573,27,MINT);}
            text((page+1)+" / "+pages(),1252,572,24,WHITE);
        }
        if(state.offers().isEmpty())text(Lang.get("trade.trades_paused"),720,678,27,GRAY);
        for(int j=0;j<3;j++){
            int id=3+3*page+j,x=50+455*j;if(id>=state.size())break;
            var item=state.item(id);boolean ok=state.check(id)==OK;
            plate(x,616,430,137,ok?0x438a96:0x2b4557,0x0c2134);
            if(trial)gem(x+49,663,20,ok?MINT:GRAY);
            fit((trial?Lang.local(item.id()):item.id())+"  × "+item.count(),x+88,659,29,322,WHITE,false);
            label(Lang.cost(state,item.price()),x+88,711,27,ok?GOLD:RED,false);
            fit(ok?Lang.get("trade.trade"):Lang.get("play.low_balance"),x+339,710,21,134,ok?MINT:GRAY,true);
        }
        box(52,775,1334,2,0x244052);
        label(trial?Lang.get("trade.demo_balance_only_no_inventory"):Lang.get("trade.select_1_6_confirm_enter"),54,816,24,GRAY,false);
        plate(1190,787,198,63,0x45718e,0x163653);text(Lang.get("meter.esc_close"),1289,818,24,WHITE);
        if(index>=0)overlay(t);
        g.dispose();return frame;
    }
    void overlay(double t){
        boolean gift=index<3,win=result==OK;
        var item=state.item(index);
        veil(0,0,1440,880,0x010713,211);
        plate(290,173,860,518,win?GOLD:0x5696ae,0x09192c);
        String title=waiting?Lang.get("trade.checking"):result==0?(gift?Lang.get("trade.claim_reward"):Lang.get("trade.confirm_trade")):win?(trial?Lang.get("trade.demo_complete"):Lang.get("trade.trade_complete")):Lang.local(STATUS[result]);
        text(title,720,232,39,win?GOLD:result>1?RED:WHITE);
        glow(720,350,122,win?GOLD:MINT);
        if(win&&t<1.15){
            double p=min(1,t/.75);
            for(int i=0;i<24;i++){
                double r=(1-pow(1-p,3))*(115+(i%4)*27),a=i*PI/12;
                gem(720+(int)(cos(a)*r),347+(int)(sin(a)*r*.54+31*p*p),max(1,(int)(14*(1-t/1.15))),World.tint[i%7][8]);
            }
            dirty=true;
        }
        if(gift)g.drawImage(ART[index],644,271,152,152,null);else if(trial)gem(720,345,55,MINT);
        if(win){bot(955,417,2.4,t,true);if(t<1.15)glow(961,330,46,GOLD);}
        fit((gift?Lang.local(NAME[index]):(trial?Lang.local(item.id()):item.id()))+"   × "+item.count(),720,460,33,790,WHITE,true);
        String note=gift?Lang.get("trade.first_claim_free"):win?Lang.get("trade.cost")+Lang.cost(state,item.price())+Lang.get("trade.left")+Lang.cost(state,state.balance()):
            Lang.get("trade.cost")+Lang.cost(state,item.price())+Lang.get("trade.available_382")+Lang.cost(state,state.balance());
        fit(note,720,509,28,759,GOLD,true);
        if(result==0){
            plate(368,553,318,82,GRAY,0x183246);text(Lang.get("trade.back"),527,594,30,WHITE);
            plate(711,553,362,82,GOLD,0x624118);text(waiting?Lang.get("trade.pending"):gift?Lang.get("trade.claim"):Lang.get("trade.trade_386"),892,594,30,GOLD);
        }else{
            plate(511,553,418,82,MINT,0x124949);text(Lang.get("trade.back_to_list"),720,594,28,MINT);
        }
        if(trial)text(Lang.get("trade.demo_only_no_actual_trade"),720,662,20,BLUE);
    }
}
