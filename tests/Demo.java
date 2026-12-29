package vein;
import java.io.*;
import java.awt.image.*;
import static vein.Machine.Phase.*;

// Render live game state and the same mixer used by the desktop player.
public final class Demo {
    static final int FPS=30;
    static final Sfx.Mix mix=new Sfx.Mix();
    static final Cabinet display=new Cabinet();
    static final byte[] rgb=new byte[Cabinet.CW*Cabinet.CH*3],pcm=new byte[4*Sfx.RATE/FPS];
    static BufferedOutputStream audio;
    static int index;
    static void frame(Machine m)throws Exception{
        Machine v=m.active();int song=v.music();
        int[] buf=((DataBufferInt)display.render(m).getRaster().getDataBuffer()).getData();
        int k=0;
        for(int x:buf){rgb[k++]=(byte)(x>>16);rgb[k++]=(byte)(x>>8);rgb[k++]=(byte)x;}
        System.out.write(rgb);
        mix.fill(pcm,song,.84f,.84f);audio.write(pcm);index++;
        m.update(1000./FPS);
    }
    public static void main(String[] args)throws Exception{
        audio=new BufferedOutputStream(new FileOutputStream("qa/mix.pcm"));
        Machine m=new Machine(91461);
        m.board=new Playfield();m.board.power=30;m.fx=mix::event;
        for(int i=0;i<18;i++)frame(m);
        m.command('A');
        for(int j=0;j<166;j++)frame(m);
        m.command('A');
        m.command('D');
        for(int j=0;j<32;j++)frame(m);
        m.command('T');
        {
            Machine.Phase prev=null;
            while(m.view!=null){
                Machine v=m.active();
                if(prev!=v.phase){System.err.printf("%.2f %s%n",index/30.,v.phase);prev=v.phase;}
                if(v.phase==PUSH&&v.age>=1350&&!v.pressed)m.command(32);
                if(v.phase==ROUND&&v.paidCount>=10&&m.speed<2){m.command('X');m.command('X');}
                if(v.phase==BONUS&&m.speed==2)m.command('X');
                frame(m);if(index>2500)throw new AssertionError();
            }
        }
        for(int j=0;j<29;j++)frame(m);
        audio.close();System.out.flush();
    }
}
