package vein;
import static vein.Machine.Phase.*;
import java.io.*;
import java.awt.image.DataBufferInt;
public class Trailer10 {
    static Show show=new Show();
    static Sfx.Mix mix=new Sfx.Mix();
    static final int fps=24;
    static byte[] pcm=new byte[4*Sfx.RATE/fps],rgb=new byte[1152*606*3];
    static int n;
    public static void main(String[] args)throws Exception{
        try(var audio=new BufferedOutputStream(new FileOutputStream("checks10/preview.pcm"))){
            Machine m=new Machine(9);m.mount();m.practice(100);m.fx=mix::event;
            m.command('D');m.command('U');
            var v=m.view;
            Machine.Phase last=null;
            while(m.view!=null&&n++<fps*30){
                if(last!=v.phase){System.err.println(n+" "+v.phase+" "+v.paidCount);last=v.phase;}
                if(v.phase==CHANCE&&v.age>=1250)m.trigger();
                int[] a=((DataBufferInt)show.render(m).getRaster().getDataBuffer()).getData();
                for(int i=0,k=0;i<1152*606;i++){int x=a[i];rgb[k++]=(byte)(x>>16);rgb[k++]=(byte)(x>>8);rgb[k++]=(byte)x;}
                System.out.write(rgb);
                mix.fill(pcm,v.music(),.84f,.84f);audio.write(pcm);
                if(v.phase==ROUND&&v.paidCount>=30&&v.pageTime>=4450)break;
                m.update(1000./fps);
            }
            if(!v.collecting()||v.chapter()!=3)throw new AssertionError("round 4");
        }
    }
}
