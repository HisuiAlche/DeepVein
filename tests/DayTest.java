package vein;
import static vein.Verify.check;
import java.nio.file.*;
import java.time.*;
import javax.imageio.ImageIO;
import java.util.Arrays;
public class DayTest {
    static void scheduling()throws Exception{
        Path file=Files.createTempFile("daytest",".ini");
        try{
            String cfg="[economy]\ntoken=deepvein:token\n[hall]\n";
            Files.writeString(file,cfg+"reset_time=16:21\ntime_zone=UTC");
            Rules.load(file);
            var d=LocalDate.of(2026,12,31);
            long t=Instant.parse("2026-12-31T16:21:00Z").toEpochMilli();
            check(BusinessDays.schedule.start(d)==t,"custom reset");
            check(BusinessDays.boundary(t-1)&&!BusinessDays.boundary(t-1)&&BusinessDays.boundary(t)
                &&!BusinessDays.boundary(t+5)&&BusinessDays.boundary(t+86400000L),"boundary");
            Files.writeString(file,cfg+"reset_time=24:00");Rules.load(file);
            check(BusinessDays.schedule.equals(BusinessDays.DEFAULT),"invalid fallback");
            Files.writeString(file,cfg);Rules.load(file);
            var s=BusinessDays.schedule;
            t=Instant.parse("2027-01-01T00:00:00Z").toEpochMilli();
            check(s.day(t-1)==d.toEpochDay()&&s.day(t)==d.toEpochDay()+1,"JST New Year");
        }finally{Files.deleteIfExists(file);}
    }
    public static void main(String[] args)throws Exception{
        scheduling();
        long[] day={20001};Hall h=new Hall();
        h.begin(false,75);h.hit(false,1);h.credit(450);
        Hall legacy=Hall.decode(h.snapshot(),true);
        BusinessDays d=legacy.days=new BusinessDays(()->day[0]);
        check(d.window[0].spins==0&&legacy.net==375,"legacy");
        legacy.begin(false,75);legacy.credit(15);day[0]++;
        check(d.advance()&&!d.advance(),"only one shift");
        legacy.hit(false,1);legacy.credit(435);
        check(d.window[0].spins==0&&d.window[1].net==375&&d.window[1].wins==1,"crossing award");
        legacy.begin(true,75);legacy.hit(true,2);legacy.credit(1500);
        check(d.window[0].best==2&&d.window[0].initial==0&&legacy.net==2175,"rush continuity");
        long saved=d.date;
        int[][] a=Arrays.stream(d.window).map(Hall::snapshot).toArray(int[][]::new);
        BusinessDays copy=new BusinessDays(()->day[0]);copy.restore(saved,a);
        check(copy.window[0].net==1425&&copy.window[1].best==1&&copy.window[0].current==0,"reload");
        d.reset();
        check(d.window[0].net==0&&d.window[1].net==375&&legacy.net==2175,"manual scope");
        day[0]+=2;copy.restore(saved,a);
        check(copy.window[0].spins==0&&copy.window[1].spins==0&&copy.window[2].net==1425,"gap");
        day[0]+=3;copy.advance();check(Arrays.stream(copy.window).allMatch(w->w.spins==0),"old days");
        for(int i=0;i<100;i++)legacy.begin(false,75);
        check(d.window[0].len==72&&d.window[0].net==-7500,"window bound");
        Machine m=new Machine(1);m.practice(100);
        var view=new Dashboard();view.key(m,'I');view.key(m,'G');
        view.down(m,1000,160);check(view.meter.page==1,"tab click");
        view.key(m,37);check(view.meter.page==0,"left");view.key(m,37);check(view.meter.page==3,"wrap");
        var dir=Files.createDirectories(Path.of("qa"));
        for(int i=0;i<4;i++){
            view.key(m,'1'+i);check(view.meter.page==i,"number");
            ImageIO.write(view.meter.render(view.example,true,true),"png",dir.resolve("day"+i+".png").toFile());
        }
        check(m.hall.spins==0,"sample isolation");
        System.out.println("Calendar, JST, custom time, clock boundary, upgrade, gap, reset, late payout, reload, 4 report tabs OK");
    }
}
