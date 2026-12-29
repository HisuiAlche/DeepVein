package vein;
import java.io.*;
import java.awt.*;
import java.awt.image.*;
import java.nio.*;
/** 25 fps bgr24 on stdout, 24 kHz stereo s16le in qa/clip.pcm. */
public class Listening{
    public static void main(String[] args)throws Exception{
        new File("qa").mkdirs();
        var out=new BufferedImage(1152,688,BufferedImage.TYPE_3BYTE_BGR);
        try(var audio=new BufferedOutputStream(new FileOutputStream("qa/clip.pcm"))){
            int[][] cuts={{0,0,75},{1,0,182},{5,96,182},{4,210,332}};
            String[] title={"いつものリーチ","返事のない坑道","ピッケの第一声","先に祝っちゃった！"};
            for(int i=0;i<cuts.length;i++){
                var cut=cuts[i];var ui=new Show();var m=new Machine(11);
                var mix=new Sfx.Mix();m.mount();m.practice(100);m.fx=mix::event;
                m.showcase(27+cut[0]);var v=m.view;
                byte[] buf=new byte[3840];var samples=ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
                for(int frame=0;frame<cut[2];frame++){
                    var screen=ui.render(m);
                    mix.fill(buf,v.music(),.84f,.84f,.84f);
                    if(frame>=cut[1]){
                        Graphics2D g=out.createGraphics();
                        g.drawImage(screen,0,0,1152,606,0,0,1152,606,null);
                        g.setColor(new Color(0x081222));g.fillRect(0,606,1152,82);
                        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                        g.setColor(new Color(0xffd669));g.setFont(new Font("Dialog",1,30));g.drawString("0"+(i+1),32,658);
                        g.setColor(Color.WHITE);g.drawString(title[i],105,658);
                        g.setColor(new Color(0x65e6db));g.setFont(new Font("Dialog",1,22));g.drawString("DEEP VEIN    /    SOUND",850,655);
                        g.fillRect(0,683,1152*(frame+1-cut[1])/(cut[2]-cut[1]),5);g.dispose();
                        System.out.write(((DataBufferByte)out.getRaster().getDataBuffer()).getData());
                        for(int k=0;k<samples.capacity();k++){
                            double x=frame+k/(double)samples.capacity();
                            double fade=Math.min(1,Math.min(x-cut[1],(cut[2]-x)/5));
                            samples.put(k,(short)(samples.get(k)*fade*.89));
                        }
                        audio.write(buf);
                    }
                    m.update(40);
                }
            }
        }
        System.out.flush();
    }
}
