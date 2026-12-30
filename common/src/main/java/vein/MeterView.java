package vein;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import static java.lang.Math.*;
import static vein.World.c;

final class MeterView extends Art {
    final BufferedImage image=new BufferedImage(1440,880,BufferedImage.TYPE_INT_RGB);
    int page;
    boolean key(int key){
        if(key>=49&&key<=52)page=key-49;
        else if(key==37||key==39)page=(page+(key==37?3:1))%4;
        else return false;
        return true;
    }
    void select(int x,int y){
        if(x>=590&&x<1398&&y>=21&&y<=101&&(x-590)%202<193)page=(x-590)/202;
    }
    BufferedImage render(Hall h,boolean sample,boolean local){
        if(h.days==null)throw new IllegalStateException("missing day records");
        return render(h.days.pages(h,BusinessDays.DEFAULT.caption()),sample,local);
    }
    BufferedImage render(BusinessDays.Pages pages,boolean sample,boolean local){
        Hall h=pages.rows()[page],live=pages.rows()[3];
        g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        box(0,0,1440,880,INK);plate(4,4,1432,872,0xb99a51,0x091326);
        fade(9,10,1422,111,0x173549,0x0d2036);
        for(int i=0;i<6;i++)poly(0x25485d,920+i*44,12,945+i*44,12,899+i*44,119,874+i*44,119);
        gem(69,62,30,MINT);label(Lang.get("board.deep_vein"),121,44,35,GOLD,false);
        label(Lang.get("meter.counter"),Lang.ja()?290:325,44,28,WHITE,false);
        String status=sample?Lang.get("meter.sample"):local?Lang.get("play.practice"):live.signal?Lang.get("meter.jackpot"):Lang.get("meter.snapshot");
        label(status+"   /   "+pages.caption().replace("日本時間",Lang.local("日本時間"))+Lang.get("meter.switch"),122,86,Math.min(20,750/(pages.caption().length()+13)),GRAY,false);
        String[] names={Lang.get("meter.today"),Lang.get("meter.yesterday"),Lang.get("meter.2_days_ago"),Lang.get("meter.lifetime")};
        for(int i=0;i<4;i++){
            int x=590+i*202;boolean chosen=page==i;
            plate(x,21,193,80,chosen?MINT:0x39617b,chosen?0x124447:0x091a30);
            if(chosen)box(x+1,97,191,4,MINT);
            text(names[i],x+96,45,27,chosen?MINT:WHITE);
            text(i==3?Lang.get("meter.all_time"):java.time.LocalDate.ofEpochDay(pages.date()-i).toString().replace('-','/'),x+96,79,19,chosen?WHITE:GRAY);
        }
        box(10,120,1420,3,0x327278);
        boolean archived=page==1||page==2;
        Hall counter=page==3?pages.rows()[0]:h;
        plate(42,143,247,128,0x208b85,0x10323e);
        text(archived?Lang.get("meter.closing_count"):Lang.get("meter.count"),165,173,24,MINT);
        String spin=Hall.display(counter.gap());
        int fs=53;
        while(fs>20&&g.getFontMetrics(face(spin,fs)).stringWidth(spin)>218)fs--;
        text(spin,165,228,fs,GOLD);
        String[] titles={Lang.get("meter.spins"),Lang.get("meter.base_spins"),Lang.get("meter.first_wins"),Lang.get("meter.wins"),Lang.get("meter.streak"),Lang.get("meter.best_run")};
        if(archived)titles[4]=Lang.get("meter.rush_wins");
        long[] values={h.spins,h.normal,h.initial,h.wins,archived?h.wins-h.initial:live.current,h.best};
        for(int i=0;i<6;i++){
            int x=322+i*181;
            if(i!=0)box(x-16,158,2,95,0x23435c);
            label(titles[i],x,177,23,GRAY,false);
            String str=String.format(java.util.Locale.ROOT,"%,d",values[i]);
            int sz=46;
            while(sz>9&&g.getFontMetrics(face(str,sz)).stringWidth(str)>152)sz--;
            label(str,x,229,sz,i==5?GOLD:i==3||i==4?MINT:WHITE,false);
        }
        plate(44,300,1352,469,0x2e506d,0x081221);
        label(Lang.get("play.net_balls"),82,360,28,GRAY,false);label(Hall.signed(h.net)+Lang.get("story.balls"),Lang.ja()?170:246,357,Lang.ja()?(abs(h.net)>99999999?30:46):Math.min(35,375/(Hall.signed(h.net).length()+6)),h.net<0?RED:MINT,false);
        text(counter.gap()<0?Lang.get("meter.marks_a_minimum_from_older"):archived?Lang.get("meter.spins_since_the_last_win"):Lang.get("meter.spins_since_last_win_or"),790,358,21,GRAY);
        text(h.len==0?Lang.get("meter.no_history"):Lang.get("meter.last")+Lang.units(h.len,"unit.spin","play.spins"),1245,360,24,WHITE);
        long[] a=h.points();long lo=a[0],hi=a[0];
        for(long n:a){lo=min(lo,n);hi=max(hi,n);}
        if(hi-lo<600){long mid=lo+(hi-lo)/2;lo=mid-300;hi=mid+300;}
        long step=50;while(step*4<hi-lo)step*=2;
        lo=Math.floorDiv(lo,step)*step;hi=max(hi,lo+step*4);
        int left=232,right=1342;
        for(int i=0;i<=4;i++){
            int y=422+69*i;long n=hi-(hi-lo)*i/4;
            line(left,y,right,y,1,0x20384f);
            String str=Hall.signed(n);text(str,138,y,min(20,223/str.length()),GRAY);
        }
        for(int i=0;i<=8;i++){int x=left+(right-left)*i/8;line(x,422,x,698,1,0x183047);}
        if(lo<=0&&hi>=0){int zero=422+(int)(276*hi/(hi-lo));line(left,zero,right,zero,2,0x6b8ca6);}
        if(h.len==0)text(archived?Lang.get("meter.no_records_for_this_day"):Lang.get("meter.records_begin_with_the_first"),793,558,31,GRAY);
        else{
            Path2D path=new Path2D.Double();int y=0;
            for(int i=0;i<a.length;i++){
                int x=left+i*(right-left)/h.len;y=422+(int)(276*(hi-a[i])/(hi-lo));
                if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
            }
            var area=(Path2D)path.clone();area.lineTo(right,699);area.lineTo(left,699);area.closePath();
            g.setPaint(new GradientPaint(0,422,new Color(0x6545dfbf,true),0,700,new Color(0x001a928e,true)));g.fill(area);
            g.setStroke(new BasicStroke(5,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(c(MINT));g.draw(path);
            glow(right,y,22,GOLD);gem(right,y,11,GOLD);
            text(Lang.units((h.spins-h.len),"unit.spin","play.spins"),left,732,19,GRAY);text(Lang.units(h.spins,"unit.spin","play.spins"),right-60,732,19,GRAY);
        }
        label(Lang.get("meter.history")+(page==3?Lang.get("meter.includes_records_before_today_s"):Lang.get("meter.payouts_count_on_the_day")),55,819,23,GRAY,false);
        if(local)label(sample?Lang.get("meter.g_live_stats"):Lang.get("meter.g_sample"),952,819,24,GOLD,false);
        plate(1184,789,210,59,0x4c7795,0x15344d);text(Lang.get("meter.esc_close"),1289,819,25,WHITE);
        g.dispose();return image;
    }
    static Hall sample(){
        Hall h=new Hall();
        long today=BusinessDays.DEFAULT.day(System.currentTimeMillis());
        long[] clock={today-2};h.days=new BusinessDays(()->clock[0]);
        for(int j=0;j<2;j++){
            clock[0]=today-2+j;
            for(int i=0;i<(j==0?54:69);i++){
                h.begin(false,75);
                if(i%23==14){h.hit(false,1);h.credit(j==0?450:1500);}
            }
            h.current=0;
        }
        clock[0]=today;
        for(int i=0;i<72;i++){
            boolean rush=i>=12&&i<24||i>=46;h.begin(rush,75);
            if(i==11||i==29||i==45||i==48||i==55||i==61||i==70){
                h.hit(rush,rush?h.current+1:1);h.credit(i==29||i==45?450:1500);
            }
            if(i==23||i==29)h.current=0;
        }
        h.current=0;
        for(int i=0;i<47;i++)h.begin(i<11,75);
        return h;
    }
}
