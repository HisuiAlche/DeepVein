package vein;
import java.util.*;
import static vein.Machine.Phase.*;
public final class Prism {
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static void rare(){
        Machine m=new Machine(314159);
        int hits=0,eligible=0,rare=0,blackouts=0;
        for(int i=0;i<1000000;i++){
            var t=m.draw();
            if(t.hit()){hits++;if(t.route()>=4)eligible++;}
            if(t.repeats()==3){
                rare++;
                check(t.hit()&&!t.revive()&&!t.rush()&&t.route()>=4,"invalid rainbow");
            }
            if(t.repeats()>=3||t.seed()==4){
                m.run=t;m.compose();
                boolean dark=m.film.stream().anyMatch(b->b.phase()==BLACKOUT);
                if(dark){blackouts++;check(t.hit()&&!t.revive(),"fake blackout");}
                if(t.repeats()==3)check(dark,"rainbow missing blackout");
                m.film.clear();m.phase=IDLE;
            }
        }
        check(rare>eligible*.07&&rare<eligible*.09&&blackouts>rare,"rare rate");
        System.out.printf("Normal draws 1000000, wins %d, eligible %d, rainbow %d, blackout %d%n",hits,eligible,rare,blackouts);
    }
    static void preview(int speed,boolean press){
        Machine m=new Machine(4857);Show s=new Show();m.fire();var run=m.run;
        var cues=new ArrayList<Integer>();m.fx=cues::add;m.speed=speed;m.command('D');
        if(press)s.click(m,252,601);else m.command('R');
        check(m.view!=null,"demo");
        int black=0,ranks=0;
        while(m.view!=null){
            Machine v=m.view;
            if(v.phase==PUSH&&press)v.fire();
            if(v.phase==SPIN){
                int lv=++ranks;check(lv==v.repeat+1,"rank order");
                v.age=v.span/2;s.render(m);v.age+=320;v.clock+=.32;
                var image=s.render(m);var colors=new HashSet<Integer>();
                for(int i=96;i<1040;i+=16)colors.add(image.getRGB(i,539)&0xffffff);
                if(lv==4)check(colors.size()>30,"no rainbow");
                else check(colors.contains(Show.TINT[lv-1]),"bad rail");
            }
            if(v.phase==BLACKOUT){
                black++;v.age=600;check(v.music()==-1&&s.render(m).getRGB(576,304)==0xff000000,"blackout");
            }
            check(v.phase!=MISS&&v.phase!=REVIVE,"false alarm");
            m.update((v.span-v.age)/(double)Machine.SPEEDS[speed]);
        }
        check(black==1&&ranks==4&&m.run==run&&m.spins==1&&m.wins==0,"demo state");
        for(int id:new int[]{35,36,37,38,13,14,39,6})check(Collections.frequency(cues,id)==1,"event "+id);
    }
    static void cutoff(){
        Sfx.Mix mix=new Sfx.Mix();byte[] b=new byte[960];
        mix.event(6);mix.event(13);mix.fill(b,2,.84f,.84f);mix.event(39);
        for(int i=0;i<110;i++){
            mix.fill(b,-1,.84f,.84f);
            if(i>=16)for(byte x:b)check(x==0,"sound after cutoff");
        }
    }
    public static void main(String[] args){
        rare();cutoff();
        for(int speed=0;speed<3;speed++)for(boolean press:new boolean[]{false,true})preview(speed,press);
        System.out.println("All 4 rail colors, manual and auto PUSH at all speeds, silent tail and demo isolation OK.");
    }
}
