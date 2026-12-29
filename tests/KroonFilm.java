package vein;
import java.io.*;
import java.awt.image.*;
import java.nio.*;
import static vein.Machine.Phase.*;
/** Actual Desktop LCD, BGR24 @25fps; stereo 24kHz signed little-endian audio. */
class KroonFilm{
 public static void main(String[] args)throws Exception{
    var m=new Machine(2);m.mount();m.practice(100);
    var mix=new Sfx.Mix();m.fx=mix::event;
    var ui=new Show();var f=new BufferedImage(1152,720,BufferedImage.TYPE_3BYTE_BGR);
    var g=f.createGraphics();byte[] buf=new byte[3840];
    var audio=ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
    new File("qa").mkdirs();m.command('G');int count=0,id=0,timer=0;
    try(var out=new BufferedOutputStream(new FileOutputStream("qa/kroon.pcm"))){
      for(int i=0;i<1150;i++){
        if(m.menu==3&&++timer>=32){m.command(id==0?'Q':'W');timer=0;}
        Machine v=m.active();
        if(id==0&&v.phase==CHANCE&&v.age>820)m.trigger();
        if((v.phase==ROUND&&v.target==100||id==1&&v.phase==ENTER)&&++count>39){
            if(id==1)break;
            id=1;count=0;m.command(27);m.command('G');v=m;
        }
        if(i%5==0)System.err.println(i/25.+" "+v.phase+" "+v.age+" "+v.mina.line+" "+v.paidCount);
        g.drawImage(ui.render(m),0,0,null);
        System.out.write(((DataBufferByte)f.getRaster().getDataBuffer()).getData());
        mix.roll=v.rollingSound();mix.fill(buf,m.menu==3?-1:v.music(),.84f,.84f,.84f);
        for(int k=0;k<audio.capacity();k++){
            double fade=count>0?Math.min(1,(40-count-k/(double)audio.capacity())/13):1;
            audio.put(k,(short)(audio.get(k)*.9*fade));
        }
        out.write(buf);m.update(40);
      }
    }
    g.dispose();System.out.flush();
 }
}
