package vein;

import java.util.*;
import java.io.*;
import java.nio.*;
import javax.sound.sampled.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import static java.lang.Math.*;

// One mixer for interactive playback and deterministic video export.
// No file I/O or mixer initialization on the Minecraft render thread.
final class Sfx {
    static final int LATCH=Mina.END,HUSH=LATCH+1,VEIN=HUSH+1,STAR=VEIN+1;
    static final int RATE=24000;
    static final String[] FILES=names();
    static String[] names(){
        String[] f=Arrays.copyOf(new String[]{"field","battle","rush","lock","power","smash","prize","ring","motor","cutoff","volley"},GUIDE+Mina.COUNT+1);
        for(int i=0;i<Mina.COUNT;i++)f[GUIDE+i]="mina"+i;
        f[GUIDE+Mina.COUNT]="festival";
        return f;
    }
    static final int MOTOR=8,CUTOFF=9,VOLLEY=10,GUIDE=11,SYN=FILES.length;
    static final float[] gain={0,.32f,.59f,.84f,1.1f};
    static boolean audibleNearby(int id){return id>=0&&id<=48||id==LATCH||id==VEIN||id==STAR;}
    static boolean speech(int id){return id>=Mina.FIRST&&id<Mina.END;}
    static final class Bank {
        static final short[][] sample=new short[FILES.length+39][];
        static {
            try{
                for(int i=0;i<FILES.length;i++){
                    try(InputStream in=Sfx.class.getResourceAsStream("/vein/audio/"+FILES[i]+".pcm")){
                        if(in==null)throw new IOException(FILES[i]);
                        byte[] bytes=in.readAllBytes();
                        if(bytes.length<8||bytes.length%4!=0)throw new IOException("PCM length");
                        var data=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
                        data.get(sample[i]=new short[data.remaining()]);
                    }catch(IOException e){
                        if(i<GUIDE)throw e;
                        sample[i]=new short[0];
                        System.err.println("DeepVein missing voice: "+FILES[i]);
                    }
                }
                for(int i=0;i<35;i++)sample[SYN+i]=synth(i);
                sample[SYN+35]=chirp(false);sample[SYN+36]=chirp(true);
                sample[SYN+37]=signal(false);sample[SYN+38]=signal(true);
            }catch(IOException e){throw new UncheckedIOException(e);}
        }
    }
    // Non-tonal mechanical transients, reel ticks and pitch sweeps.
    // Separate non-musical effects: cracking ore with a double upward sweep, or a glass pin.
    static short[] signal(boolean star){
        int frames=star?12300:25560;short[] data=new short[frames*2];
        double a=0,b=0;var noise=new Random(901);
        for(int j=0;j<frames;j++){
            double t=j/(double)RATE,q=max(0,t-.14),u=q<.205?q:q-.205;
            double hz=star?2210+570*exp(-t*80):t<.14?90+420*exp(-t*38):530+2010*(1-exp(-u*12));
            a+=2*PI*hz/RATE;b+=2*PI*hz*(star?1.539:1.016)/RATE;
            double env=star?exp(-10*t):t<.14?exp(-14*t):min(1,u*170)*exp(-u*(q<.205?6:4.8));
            double crack=(noise.nextDouble()-.5)*exp(-t*85);
            double v=env*(sin(a)+.37*sin(2*a))+.58*crack;
            double gain=star?10400:17500;
            for(int k=0;k<2;k++)
                data[j*2+k]=(short)(gain*min(1,t*600)*min(1,(frames-j)/120.)*tanh(v+env*(.46+.15*k)*sin(b)));
        }
        return data;
    }
    static short[] synth(int id){
        double[] durations={.083,.64,.22,.25,.63,.76,.86,.37,.26,.48,.43,.59,.38,.56,.29,.35,.23,.76,.64,.86,.65,.38,.92,.77,.21,.33,.13,.26,.31,.17,.19,.24,.069,.082,.096};
        int n=(int)(RATE*durations[id]);
        short[] data=new short[n*2];Random rand=new Random(id);
        double a=0,noise=0,lo=0;
        for(int i=0;i<n;i++){
            double p=i/(double)n, sec=i/(double)RATE, raw=rand.nextDouble()*2-1;
            noise=.73*noise+.27*raw;lo=lo*.964+raw*.036;
            double f=switch(id){
                case 1,17->66+472*pow(1-p,3);
                case 32,33,34->(1670-238*(id-32))*exp(-1.2*p);
                case 0,26->1450-390*p;
                case 29,30,31->(id-28)*78+840*exp(-p*18);
                case 23->rightRamp((p*3)%1);
                case 4,9,11,18,20->(180+id*15)*(1+3.7*((p*3)%1));
                case 5->900+sin(p*34)*560+600*p;
                case 19->69+980*p*p;
                case 22->1040+440*((p*13)%1);
                case 7,8,12,21->220+1740*p;
                case 25->1400+sin(p*23)*440;
                case 27->1120-540*p;
                default->56+228*exp(-p*14);
            };
            a+=PI*2*f/RATE;
            double env=min(1,i/42.)*min(1,(n-i)/400.);
            double v=switch(id){
                case 32,33,34->(sin(a)*.55+raw*.58)*exp(-p*6);
                case 0,26->(.65*sin(a)+.32*sin(2.45*a)+raw*.25)*exp(-p*6);
                case 1,17->(.73*sin(a)+.36*noise+.18*sin(1.011*a))*exp(-p*3);
                case 3,14,15,24,28->(sin(a)+noise*1.4+lo)*exp(-p*5);
                case 29,30,31->(.67*sin(a)+noise+raw*.32+sin(a*3.17)*.34)*exp(-p*7);
                case 4,5,9,11,18,20,23->rightTone(a)*(.62+.38*cos(sec*PI*(id==5?24:17)));
                case 7,8,12,21->(2*noise+.19*sin(a)+.25*raw)*sin(PI*p);
                case 19->.56*sin(a)*p+sin(sec*PI*114)*.65*pow(.5+.5*cos(sec*PI*6),6);
                case 22->(.41*sin(a)+.33*sin(1.88*a))*exp(-(p*13%1)*4);
                case 13->sin(a*6)*pow(.5+.5*cos(PI*sec*12),3)*.84;
                case 25,27->(sin(a)*.51+sin(a*1.88)*.32+noise)*exp(-p*4);
                default->(sin(a)*.86+lo*3+noise*.45)*exp(-p*4.1);
            };
            int val=(int)(tanh(v)*env*19500);
            data[i*2]=data[i*2+1]=(short)val;
        }
        return data;
    }
    // Same linear pitch ramp and slightly detuned partials as the right-shot cue (23).
    // Each burst restarts low. Only the final one locks onto the top of the glide.
    static double rightRamp(double p){return 525*(1+3.7*p);}
    static double rightTone(double a){return .47*sin(a)+.29*sin(a*1.015)+.17*sin(2.04*a);}
    static short[] chirp(boolean win){
        int count=win?4:3;
        int period=win?4488:3312; // 187 / 138 ms
        int rise=period-384,hold=win?3888:3456;
        double[] mix=new double[((count-1)*period+rise+hold+2400)*2];
        for(int k=0;k<count;k++){
            boolean tail=k==count-1;
            int length=rise+(tail?hold:0);
            double phase=0;
            for(int i=0;i<length;i++){
                double t=i/(double)RATE,p=min(1.,i/(double)rise);
                // Very short downward snap into the main upward sweep.
                double f=rightRamp(p)*(win?1.126:1.085)+4700*exp(-t/.0017);
                phase+=2*PI*f/RATE;
                double env=min(1,i/29.)*min(1,(length-i)/(tail?2304.:292.));
                double tremolo=.84+.16*cos(2*PI*8.5*t);
                double core=rightTone(phase);
                double edge=.335*sin(phase*2)+.192*sin(phase*3)+.107*sin(phase*.991);
                double tone=(.81*tanh(1.92*core)+edge)*env*tremolo;
                int at=2*(k*period+i);
                for(int c=0;c<2;c++){
                    double v=tone*(c==k%2?1:.93);
                    mix[at+c]+=v;
                    mix[at+c+(c==0?1128:1488)]+=.17*v;
                    mix[at+c+(c==0?3192:2688)]+=.079*v;
                }
            }
        }
        // Layer the very same metallic shimmer used for ROUND, with a
        // short fade so it clears the following jackpot cue.
        short[] ring=Bank.sample[7];
        short[] pcm=new short[mix.length];
        for(int i=0;i<mix.length/2;i++){
            double pos=i*1.54,frac=pos-(int)pos;
            double env=min(1,i/72.)*min(1,(mix.length/2-i)/3000.);
            for(int c=0;c<2;c++){
                int a=(int)pos*2+c;
                double shimmer=a+2<ring.length?(ring[a]*(1-frac)+ring[a+2]*frac)/32768.:0;
                pcm[i*2+c]=(short)(20300*tanh(mix[i*2+c]+1.18*shimmer*env));
            }
        }
        // Light high shelf on this cue only. Work backwards to use the dry sample.
        for(int i=pcm.length-1;i>=2;i--)
            pcm[i]=(short)round(pcm[i]+.24*(pcm[i]-pcm[i-2]));
        return pcm;
    }
    static final class Voice {
        short[] data;final boolean guide;
        double pos,step;
        float l,r;int release=-1;
        Voice(int index,double pitch,double vol,double pan,int millis){
            guide=index>=GUIDE&&index<SYN-1;data=Bank.sample[index];step=pitch;pos=-millis*24;
            l=(float)(vol*(1-max(pan,0)));r=(float)(vol*(1+min(pan,0)));
        }
    }
    static final class Mix {
        int roll,grain=142189;
        float rumble,pan,texture,angle;
        ArrayList<Voice> voices=new ArrayList<>();
        float[] levels=new float[4];int[] cursor=new int[4];
        int last=-1,duck;float fx,vocal,bed=1;
        void add(int src,double pitch,double vol,double pan,int delay){
            if(voices.size()>=40)voices.remove(0);
            voices.add(new Voice(src,pitch,vol,pan,delay));
        }
        void releaseMotor(){
            for(Voice v:voices)if(v.data==Bank.sample[MOTOR]&&v.release<0)v.release=240;
        }
        void event(int id){
            if(id<0){rumble=0;roll=0;voices.clear();Arrays.fill(levels,0);fx=vocal=0;bed=1;duck=0;return;}
            if(id==VEIN||id==STAR){add(SYN+(id==STAR?38:37),1,.90,0,0);return;}
            if(id==HUSH){
                for(Voice v:voices)if(v.release<0)v.release=300;
                duck=0;return;
            }
            if(id==LATCH){
                add(3,1.21,.72,0,0);add(SYN+30,1.37,.8,0,41);
                for(int i=0;i<6;i++)add(7,1.08+i*.26,.25,(i%2==0?-1:1)*(.22+i*.11),80+i*88);
                return;
            }
            if(speech(id)){
                int i=GUIDE+id-Mina.FIRST,delay=id>=63?0:id>=59?105:id==49?460:275;
                if(Bank.sample[i].length==0){
                    if(id>=63&&id<=66){
                        for(int k=14;k<=17;k++)if(Bank.sample[GUIDE+k].length>0){i=GUIDE+k;break;}
                    }
                    if(Bank.sample[i].length==0)return;
                }
                for(Voice v:voices)if(v.guide&&v.release<0)v.release=300;
                add(i,1,1,0,delay);
                duck=Bank.sample[i].length/2+delay*24;
                return;
            }
            if(!audibleNearby(id))return;
            // The first spin stays light. Re-starts stack an additional
            // mechanism, a stereo sweep and finally the full crystal cascade.
            switch(id){
                case 47,48->{add(SYN+(id==47?35:36),1,id==47?.65:.73,0,0);return;}
                case 45->{add(SYN+26,1.15,.55,.35,0);add(SYN+0,1.31,.34,.12,42);return;}
                case 46->{add(SYN+22,1.54,.64,.25,0);add(3,1.3,.35,0,0);return;}
                case 40->{add(3,2.72,.19,0,0);add(SYN+31,1.5,.33,0,0);return;}
                case 41,42->{add(SYN+32,id==41?1.68:1.43,.17,id==41?-.63:.63,0);return;}
                case 43->{add(4,2.48,.47,0,0);add(3,1.85,.51,-.4,0);add(3,1.57,.50,.4,125);return;}
                case 44->{add(5,.76,.70,0,0);add(3,1.03,.61,0,0);add(SYN+15,.65,.86,0,0);return;}
                case 35->{add(SYN+8,1,.38,0,0);add(3,1.84,.22,0,15);return;}
                case 36->{add(SYN+9,1,.6,0,0);add(4,2.26,.49,0,0);add(3,1.62,.48,.24,125);return;}
                case 37->{
                    add(5,1.31,.63,0,0);add(4,1.75,.6,0,0);
                    add(SYN+11,1.14,.55,-.42,60);add(SYN+11,1.28,.41,.42,234);return;
                }
                case 38->{
                    add(5,.94,.75,0,0);add(6,1.98,.85,0,65);
                    add(7,2.45,.46,-.45,192);add(7,3.02,.48,.45,325);return;
                }
                case 39->{voices.clear();Arrays.fill(levels,0);add(CUTOFF,1,.78,0,0);return;}
                case 13->{add(MOTOR,1,.54,0,0);add(3,1.8,.33,0,0);return;}
            }
            double pan=id==29?-.54:id==30?.54:0;
            add(SYN+id,1,id>=32?.49:id==0||id==8||id==12?.41:id==22?.53:.68,pan,0);
            switch(id){
                case 1->add(3,.66,.27,0,6);
                case 3->add(3,1,.67,0,0);
                case 4->{add(7,2.9,.32,0,5);add(SYN+4,1.12,.23,.4,115);}
                case 5->{add(5,1.54,.5,0,0);add(7,2.7,.5,0,45);}
                case 6->{add(5,.88,.58,0,0);add(VOLLEY,1,1.05,0,30);}
                case 9,11->{add(4,id==9?2.26:1.84,.61,0,0);add(3,1.62,.48,.24,125);}
                case 10,12->{add(3,1.24,.58,-.36,0);add(5,1.3,.72,.35,165);}
                case 14->{releaseMotor();add(3,2,.7,0,0);}
                case 15->releaseMotor();
                case 16->add(3,1.67,.17,0,0);
                case 17->{add(5,.69,.45,0,0);add(SYN+1,.92,.66,0,166);}
                case 18->{add(5,1.07,.82,0,0);add(7,2.3,.59,0,115);}
                case 19->add(4,1.54,.77,0,100);
                case 20->{add(5,1,.77,0,0);add(6,2.17,.85,0,55);}
                case 21->add(4,1.66,.65,0,0);
                case 22,23->add(7,id==22?2.68:1.54,.54,0,0);
                case 24,28->add(3,id==24?2.1:1.45,.28,0,0);
                case 31->add(3,2.36,.3,0,0);
            }
        }
        static int output(float bus,float speech){
            double backing=30900*tanh(bus/27300);
            if(speech==0)return (int)backing;
            // Linear voice path. Only soften unusually high combined peaks,
            // leaving the existing backing signal untouched at zero speech.
            double sum=backing+speech;
            double knee=max(26624,abs(backing));
            if(abs(sum)<=knee)return (int)sum;
            double headroom=31000-knee;
            return (int)copySign(knee+headroom*tanh((abs(sum)-knee)/headroom),sum);
        }
        void fill(byte[] out,int track,float music,float se){fill(out,track,music,se,se);}
        void fill(byte[] out,int track,float music,float se,float voice){
            if(track!=last&&track>=0&&track!=0&&levels[track]<.015)cursor[track]=0;
            last=track;
            for(int i=0;i<out.length;i+=4){
                float l=0,r=0,speech=0;
                if(duck>0)duck--;
                bed+=((duck>0&&voice>0?.40f:1f)-bed)*(duck>0?.002f:.00025f);
                for(int j=0;j<4;j++){
                    float target=track==j?music*bed*(j==3?.90f:j==2?.70f:j==0?.42f:.5f):0;
                    levels[j]+=(target-levels[j])*(target==0?.0013f:.0005f);
                    if(levels[j]<.0001f&&target==0)continue;
                    var buf=Bank.sample[j==3?SYN-1:j];if(buf.length==0)continue;int a=cursor[j];l+=buf[a]*levels[j];r+=buf[a+1]*levels[j];cursor[j]=(a+2)%buf.length;
                }
                fx+=(se-fx)*.007f;vocal+=(voice-vocal)*.007f;
                for(int v=voices.size()-1;v>=0;v--){
                    Voice h=voices.get(v);
                    if(h.pos<0){if(h.release>=0)voices.remove(v);else h.pos++;continue;}
                    if(h.release==0){voices.remove(v);continue;}
                    if(h.release>0){float step=1-1f/h.release--;h.l*=step;h.r*=step;}
                    int a=(int)h.pos*2;
                    if(a+3>=h.data.length){voices.remove(v);continue;}
                    float f=(float)(h.pos-(int)h.pos);
                    // The guide is centered mono at native rate. Keep it out of the FX saturator.
                    if(h.guide){
                        speech+=vocal*h.l*h.data[a];
                        h.pos+=h.step;
                        continue;
                    }
                    float weight=fx*bed;
                    l+=weight*h.l*(h.data[a]*(1-f)+h.data[a+2]*f);
                    r+=weight*h.r*(h.data[a+1]*(1-f)+h.data[a+3]*f);
                    h.pos+=h.step;
                }
                // Continuous wheel noise. Speed controls the density of rail joints and grit.
                if(roll!=0||rumble>.001f){
                    int speed=roll>>>8;
                    rumble+=((roll==0?0:1200+speed*11)-rumble)*.004f;
                    if(roll!=0)pan+=(((roll&255)-101)*.008f-pan)*.002f;
                    grain^=grain<<13;grain^=grain>>>17;grain^=grain<<5;
                    texture+=((grain/2147483648f)-texture)*(.17f+speed*.0014f);
                    angle+=(51+speed*.94f)/24000;
                    if(angle>=1)angle-=1;
                    float wheel=fx*rumble*(texture*(1.4f+1.6f*angle)+.46f*(1-4*abs(angle-.5f)));
                    l+=wheel*(1-pan);r+=wheel*(1+pan);
                }
                int left=output(l,speech),right=output(r,speech);
                out[i]=(byte)left;out[i+1]=(byte)(left>>8);out[i+2]=(byte)right;out[i+3]=(byte)(right>>8);
            }
        }
    }
    static final ConcurrentLinkedQueue<Integer> commands=new ConcurrentLinkedQueue<>();
    static volatile int track=-1;
    static volatile float music=.84f,effects=.84f,voice=.84f;
    static volatile long heartbeat;
    static volatile boolean running,broken;
    static volatile int motion;
    static void sync(Machine root){
        motion=!root.checking&&root.menu==0?root.active().rollingSound():0;
        track=!root.checking&&root.menu==0?root.active().music():-1;
        if(root.menu==3&&root.album.song)track=3;
        if(root.audio.open&&!root.checking&&System.nanoTime()<root.audio.musicUntil)track=0;
        music=root.checking?0:root.audio.gain(SoundLevels.MUSIC);
        effects=root.checking?0:root.audio.gain(SoundLevels.EFFECTS);
        voice=root.checking?0:root.audio.gain(SoundLevels.VOICE);
        heartbeat=System.nanoTime();
        if(!running&&!broken&&(track>=0||motion!=0||!commands.isEmpty()))launch();
    }
    static void stop(){
        motion=0;track=-1;music=effects=voice=0;heartbeat=0;commands.clear();if(running)commands.offer(-1);
    }
    static void nearby(float volume,ArrayDeque<Integer> cues){nearby(volume,cues,null);}
    static void nearby(float volume,ArrayDeque<Integer> cues,int[] frame){
        motion=frame!=null&&frame[88]>0&&frame[1]==Machine.Phase.IMPACT.ordinal()&&(frame[91]>>10)>=-20
            ?101+Math.round(frame[89]*.1f)+(min(255,(frame[91]&1023)*30/64)<<8):0;
        track=-1;music=voice=0;effects=volume;heartbeat=System.nanoTime();
        while(!cues.isEmpty()){
            int id=cues.removeFirst();
            if(volume>0&&audibleNearby(id))play(id);
        }
        if(!running&&!broken&&volume>0&&(motion!=0||!commands.isEmpty()))launch();
    }
    static void play(int id){if(!broken)commands.offer(id);}
    static synchronized void launch(){
        if(running)return;running=true;
        Thread th=new Thread(()->{
            try{
                Mix mixer=new Mix();int check=Bank.sample.length;
                AudioFormat fmt=new AudioFormat(RATE,16,2,true,false);
                try(SourceDataLine line=AudioSystem.getSourceDataLine(fmt)){
                    line.open(fmt,5760);line.start();byte[] buf=new byte[960];int idle=0;
                    while(idle<180){
                        boolean awake=System.nanoTime()-heartbeat<420000000L;
                        for(Integer id;(id=commands.poll())!=null;)mixer.event(id);
                        int song=awake?track:-1;
                        mixer.roll=awake?motion:0;
                        mixer.fill(buf,song,music,awake?effects:0,awake?voice:0);line.write(buf,0,buf.length);
                        idle=song<0&&mixer.roll==0&&mixer.voices.isEmpty()?idle+1:0;
                    }
                }
            }catch(Exception|LinkageError e){broken=true;System.err.println("DeepVein audio unavailable: "+e);}
            finally{running=false;}
        },"DeepVein audio");th.setDaemon(true);th.start();
    }
}
