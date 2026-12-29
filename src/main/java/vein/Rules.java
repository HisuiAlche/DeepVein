package vein;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;

final class Rules {
    static final int[] ODDS={54,46,38,34,29,24};
    static final int[] BETS={1,2,5,10};
    static String defaultIni() throws IOException {
        try(InputStream in=Rules.class.getResourceAsStream("/vein/deepvein.example.ini")){
            if(in==null)throw new IOException("初期設定がありません");
            return new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
        }
    }
    static final int UNIT=75;
    static int bowlPercent=50,guestRadius=24,guestPeriod=4;
    static int celebration=16;
    static boolean notifyTen=true,guestDisplay=true;
    record Config(Chips chips,int unit){String token(){return chips.ids[0];}}
    static String read(Path file) throws IOException {return load(file).token();}
    static Config load(Path file) throws IOException {
        if(Files.notExists(file))Files.writeString(file,defaultIni(),StandardOpenOption.CREATE_NEW);
        var lines=Files.readAllLines(file);Chips chips=Chips.parse(lines);
        int pct=50,radius=24,hz=5,fest=16;boolean notify=true,display=true;
        String reset="09:00",zone="Asia/Tokyo";
        String section="",rate=null;
        for(String line:lines){
            String s=line.replace("\uFEFF","").trim();
            if(s.isEmpty()||s.startsWith("#")||s.startsWith(";"))continue;
            if(s.startsWith("[")&&s.endsWith("]")){section=s;continue;}

            String[] pair=s.split("=",2);
            if(!section.equals("[economy]")){
                String key=section+pair[0].trim();
                if(pair.length==2)try{
                    switch(key){
                        case "[challenge]kroon_percent"->pct=Integer.parseInt(pair[1].trim());
                        case "[hall]reset_time"->reset=pair[1].trim();
                        case "[hall]time_zone"->zone=pair[1].trim();
                        case "[hall]celebration_radius"->fest=Integer.parseInt(pair[1].trim());
                        case "[hall]notify_ten","[spectator]display"->{
                            String flag=pair[1].trim();
                            if(!flag.equalsIgnoreCase("true")&&!flag.equalsIgnoreCase("false"))throw new IOException("expected true/false for "+key);
                            if(section.equals("[hall]"))notify=Boolean.parseBoolean(flag);else display=Boolean.parseBoolean(flag);
                        }
                        case "[spectator]radius"->radius=Integer.parseInt(pair[1].trim());
                        case "[spectator]updates_per_second"->hz=Integer.parseInt(pair[1].trim());
                    }
                }catch(NumberFormatException e){throw new IOException("Invalid "+key,e);}
                continue;
            }
            if(pair[0].trim().equals("balls_per_stake")){
                if(rate!=null||pair.length!=2)throw new IOException("Duplicate or empty balls_per_stake");
                rate=pair[1].trim();
            }
        }
        if(rate!=null&&!Set.of("50","75","150").contains(rate))throw new IOException("[economy] balls_per_stake=50, 75 or 150");
        if(pct<0||pct>85||radius<0||radius>24||(hz!=4&&hz!=5&&hz!=10))throw new IOException("[challenge]kroon_percent 0..85, [spectator]radius 0..24, updates_per_second 4/5/10");
        if(fest<0||fest>32)throw new IOException("[hall]celebration_radius 0..32");
        try{
            if(!reset.matches("([01][0-9]|2[0-3]):[0-5][0-9]"))throw new java.time.DateTimeException("HH:mm");
            BusinessDays.schedule=new BusinessDays.Schedule(java.time.LocalTime.parse(reset),java.time.ZoneId.of(zone));
        }catch(java.time.DateTimeException ex){
            BusinessDays.schedule=BusinessDays.DEFAULT;
            System.err.println("[Deep Vein] Invalid [hall] reset_time/time_zone. Using 09:00 Asia/Tokyo.");
        }
        BusinessDays.next=0;
        celebration=fest;notifyTen=notify;guestDisplay=display;
        bowlPercent=pct;guestRadius=radius;guestPeriod=20/hz;
        return new Config(chips,rate==null?UNIT:Integer.parseInt(rate));
    }
    static boolean manager(UUID owner,UUID user,boolean key,boolean occupied){
        return user.equals(owner)&&key&&!occupied;
    }
    static int rounds(Machine.Ticket t){
        return !t.hit()?0:t.upgrade()||t.rush()||t.digit()==7?10:3;
    }
    static int payout(Machine.Ticket t){return rounds(t)*Machine.PER_ROUND*Machine.PER_BALL;}
    // Unstarted stock is refundable, even while parked during ST.
    static final class Ledger {
        private final IntPredicate take;
        private final LongConsumer give;
        private final int bet,unit;
        int remaining,held;long reserved,invested;
        Runnable checkpoint=()->{};
        private boolean closed;
        // Normal reservations can be parked for the entire ST. Their funding
        // sources must follow the appropriate queue, not a shared FIFO.
        final Deque<Boolean> normal=new ArrayDeque<>(),rush=new ArrayDeque<>();
        int fromBank;
        long due(){return reserved+((long)held+remaining)/unit*bet;}
        void credit(){
            if(closed||remaining<Machine.PER_BALL)throw new IllegalStateException("unexpected payout");
            remaining-=Machine.PER_BALL;held+=Machine.PER_BALL;
        }
        Ledger(int bet,IntPredicate take,LongConsumer give){this(bet,UNIT,take,give);}
        Ledger(int bet,int unit,IntPredicate take,LongConsumer give){
            if(unit!=50&&unit!=75&&unit!=150)throw new IllegalArgumentException("exchange");
            this.unit=unit;this.bet=bet;this.take=take;this.give=give;}
        boolean reserve(){return reserve(false);}
        boolean reserve(boolean st){
            if(closed||held>Integer.MAX_VALUE-100000||invested>Long.MAX_VALUE-bet)return false;
            boolean bank=held>=unit;
            if(bank){held-=unit;fromBank+=unit;}
            else {
                if(!take.test(bet))return false;
                invested+=bet;
            }
            (st?rush:normal).addLast(bank);reserved+=bet;checkpoint.run();return true;
        }
        void start(Machine.Ticket t){
            if(closed||reserved<bet||remaining!=0)throw new IllegalStateException("unfunded spin");
            if((t.rush()?rush:normal).removeFirst())fromBank-=unit;
            reserved-=bet;remaining=payout(t);checkpoint.run();
        }
        void settle(){
            if(remaining!=0)throw new IllegalStateException("incomplete award");
        }
        long refund(){return (long)held/unit*bet+reserved;}
        void close(){
            if(closed)return;
            closed=true;
            long n=due();normal.clear();rush.clear();fromBank=0;
            reserved=0;held=remaining=0;
            if(n>0)give.accept(n);
        }
    }
}
