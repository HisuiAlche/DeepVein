package vein;

import java.time.*;
import java.util.function.LongSupplier;

/** Three dated windows in addition to the original lifetime Hall.
 * Each spin keeps its starting window, even during a midnight/closing payout. */
final class BusinessDays {
    static final ZoneId JST=ZoneId.of("Asia/Tokyo");
    static final Schedule DEFAULT=new Schedule(LocalTime.of(9,0),JST);
    record Schedule(LocalTime time,ZoneId zone){
        long start(LocalDate date){return date.atTime(time).atZone(zone).toInstant().toEpochMilli();}
        long day(long now){
            LocalDate date=Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
            return date.toEpochDay()-(now<start(date)?1:0);
        }
        String caption(){return time+"  "+(zone.equals(JST)?"日本時間":zone.getId());}
    }
    static Schedule schedule=DEFAULT;
    // The server checks a single timestamp per tick, with no scan of idle tables.
    static long next,previous;
    static boolean boundary(long now){
        boolean due=now>=next||now<previous;
        previous=now;
        if(due)next=schedule.start(LocalDate.ofEpochDay(schedule.day(now)+1));
        return due;
    }
    final LongSupplier clock;
    final Hall[] window={new Hall(),new Hall(),new Hall()};
    long date;
    Hall started;
    BusinessDays(LongSupplier clock){
        this.clock=clock;date=clock.getAsLong();
    }
    static BusinessDays server(){return new BusinessDays(()->schedule.day(System.currentTimeMillis()));}
    static BusinessDays local(){return new BusinessDays(()->DEFAULT.day(System.currentTimeMillis()));}
    boolean advance(){
        long now=clock.getAsLong();
        // Never discard a newer window if the machine clock moves backwards.
        if(now<=date)return false;
        int n=(int)Math.min(3,now-date);
        for(int i=2;i>=0;i--)window[i]=i>=n?window[i-n]:new Hall();
        date=now;
        return true;
    }
    void begin(boolean rush,int unit){
        advance();started=window[0];started.begin(rush,unit);
    }
    void reset(){
        advance();window[0]=new Hall();started=null;
    }
    void restore(long saved,int[][] data){
        if(saved<0||saved>365241780471L||data.length!=3)return;
        date=saved;
        for(int i=0;i<3;i++){
            Hall h=Hall.decode(data[i],true,true);
            window[i]=h==null?new Hall():h;
        }
        advance();
    }
    Pages pages(Hall lifetime,String caption){
        advance();
        return new Pages(date,caption,new Hall[]{window[0],window[1],window[2],lifetime});
    }
    record Pages(long date,String caption,Hall[] rows){}
}
