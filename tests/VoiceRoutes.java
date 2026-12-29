package vein;
import java.util.*;
import static vein.Machine.Phase.*;
import javax.imageio.ImageIO;
import java.io.*;
class VoiceRoutes {
    static void ok(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    static int[] spin(Machine m,boolean st){
        int[] num=new int[8];m.left=st?6:0;
        for(int i=0;i<300000;i++){
            var t=m.draw();m.run=t;m.mina.plan(m);
            int v=m.mina.secret,r=m.mina.rank;
            if(v!=0)ok(t.hit()&&!st&&t.route()>=4,"premium miss");
            if(t.route()==-2)continue;
            int j=v!=0?3:r;
            num[2*j]++;if(t.hit())num[2*j+1]++;
        }
        for(int k=0;k<3;k++)ok(num[k*2]>num[2*k+1]&&num[2*k+1]>0,"ordinary");
        for(int k=1;k<3;k++)ok((long)num[k*2+1]*num[2*k-2]>(long)num[2*k]*num[2*k-1],"lift");
        return num;
    }
    static void routes(){
        for(int i=1;i<=6;i++){
            var m=new Machine(0x971243L+i);m.setting=i;
            System.out.println("300000 normal, setting "+i+" "+Arrays.toString(spin(m,false)));
        }
        System.out.println("300000 ST "+Arrays.toString(spin(new Machine(115),true)));
    }
    static void show()throws Exception{
        var m=new Machine(11);m.mount();m.practice(90);
        var d=new Dashboard();var x=new Machine(99);x.mount();
        new File("qa").mkdirs();
        for(int i=0;i<9;i++){
            d.key(m,'D');d.key(m,'N');
            if(i==1)ImageIO.write(d.render(m),"png",new File("qa/gallery.png"));
            List<Integer> events=new ArrayList<>();m.fx=k->{if(k>=63)events.add(k-49);};
            if(i%2==0)d.key(m,'1'+i);
            else d.down(m,64+137+i%3*322,180+172+i/3*60);
            ok(m.view!=null,"missing demo "+i);
            var v=m.view;int stop=0;
            for(int k=0;k<600;k++){
                if(v.phase==SPIN&&v.age<1154)ok(v.mina.reveal==0||i==2,"early");
                if(v.phase==SPIN&&v.age==1160)stop=events.size();
                if(k%4==0)d.cabinet.lcd.render(m);
                if(v.phase==REACH&&v.age>=1040&&v.age<1080||v.phase==TITLE&&v.age>=600&&v.age<640||v.phase==PAUSE&&v.age>=400&&v.age<440){
                    ImageIO.write(d.cabinet.lcd.render(m),"png",new File("qa/"+i+v.phase+".png"));
                }
                var a=RelayState.capture(m,true,new int[]{Mina.END,42,63,1});
                ok(RelayState.valid(a),"wire");var g=RelayState.spectator(a);RelayState.apply(g,x);
                ok(x.mina.line==v.mina.line&&x.mina.reveal==v.mina.reveal&&g[49]==0&&g[51]==0&&g[50]==42&&g[48]==-1,"guest");
                if(v.phase==WIN||v.phase==MISS)break;
                m.update(40);
            }
            ok(stop==(i==1||i==6?0:i==2?2:1),"right stop "+i+" "+events);
            if(i==1)ok(events.contains(54)&&events.contains(55),"echo");
            if(i>=2&&i<=5)ok(events.contains(48+i),"rare");
            if(i==6)ok(events.stream().noneMatch(z->z>=14&&z<18),"silence");
            if(i==7||i==8)ok(events.stream().anyMatch(z->z>=18&&z<24),"power");
            ok((i==0||i==7)==(v.phase==MISS),"demo outcome");
            System.out.println("demo "+(i+1)+" "+events);
            d.key(m,27);ok(m.view==null&&m.spins==0&&m.balance==90,"demo contamination");
        }
    }
    public static void main(String[] args)throws Exception{routes();show();}
}
