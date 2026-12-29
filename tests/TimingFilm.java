package vein;
import java.io.*;
import java.awt.image.*;
import java.nio.*;
import static vein.Machine.Phase.*;
/** 1152x720 BGR24 video on stdout, stereo 24 kHz PCM to qa/timing.pcm. */
class TimingFilm{
    public static void main(String[] args)throws Exception{
        var m=new Machine(2);m.mount();m.practice(100);
        var mix=new Sfx.Mix();m.fx=mix::event;
        var ui=new Show();var f=new BufferedImage(1152,720,BufferedImage.TYPE_3BYTE_BGR);
        var g=f.createGraphics();
        byte[] buf=new byte[3840];
        var audio=ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        new File("qa").mkdirs();m.command('G');int round=0;
        try(var out=new BufferedOutputStream(new FileOutputStream("qa/timing.pcm"))){
            for(int i=0;i<850;i++){
                if(i==25)m.command('F');
                if(i==200)m.command(27);
                if(i==220)m.command('Y');
                Machine v=m.active();
                if(v.phase==PUSH&&v.age>600)v.fire();
                if(v.phase==ROUND)round++;
                if(round>110)break;
                if(i%10==0)System.err.println(i/25.+" "+v.phase+" "+v.age+" "+v.mina.line);
                g.drawImage(ui.render(m),0,0,null);
                System.out.write(((DataBufferByte)f.getRaster().getDataBuffer()).getData());
                mix.fill(buf,m.menu==3?(m.album.song?3:-1):v.music(),.84f,.84f,.84f);
                for(int k=0;k<audio.capacity();k++){
                    double pos=i+k/(double)audio.capacity();
                    double fade=round>0?Math.min(1,(111-round-k/(double)audio.capacity())/10):pos<200?Math.min(1,(200-pos)/13):1;
                    audio.put(k,(short)(audio.get(k)*.9*fade));
                }
                out.write(buf);
                m.update(40);
            }
        }
        g.dispose();System.out.flush();
    }
}
