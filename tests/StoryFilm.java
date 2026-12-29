package vein;
import java.awt.*;
import java.awt.image.*;
import java.io.*;
import java.nio.*;
import static vein.Machine.Phase.*;
/** Captures 25 fps bgr24 to stdout and 24 kHz stereo signed PCM to qa/story.pcm. */
public class StoryFilm {
    static final BufferedImage frame=new BufferedImage(1152,688,BufferedImage.TYPE_3BYTE_BGR);
    static final byte[] buffer=new byte[3840];
    static final ShortBuffer samples=ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
    static OutputStream pcm;
    static int number;
    static void take(int chain,int round,int length,String caption) throws Exception{
        var root=new Machine(12);root.mount();root.practice(100);
        Journal.demo(root,chain,true,round==0);
        var v=root.view;
        Show show=new Show();var mixer=new Sfx.Mix();
        if(round!=0){
            while(v.phase!=AIM)v.tick(v.span-v.age);
            while(v.phase!=ROUND||v.chapter()<round-1){
                if(v.collecting())v.award();else v.tick(v.span-v.age);
            }
            if(round==11)throw new IllegalStateException();
            v.fx=mixer::event;v.guide();
        }else{
            while(v.phase!=PUSH)v.tick(v.span-v.age);
            v.fx=mixer::event;mixer.event(13);
        }
        for(int i=0;i<length;i++){
            if(round==0&&i==16)v.fire();
            if(chain==10&&i==112)while(v.phase==ROUND)v.award();
            var lcd=show.render(root);
            Graphics2D g=frame.createGraphics();
            g.drawImage(lcd,0,0,1152,606,0,0,1152,606,null);
            g.setColor(new Color(0x071426));g.fillRect(0,606,1152,82);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new Font("Dialog",1,31));g.setColor(new Color(0xffd978));g.drawString(chain+" 連",34,657);
            g.setColor(Color.white);g.drawString(caption,148,657);
            g.setColor(new Color(0x62eddb));g.setFont(new Font("Dialog",1,20));g.drawString("DEEP VEIN     /     STORY",847,655);
            g.fillRect(0,684,1152*(i+1)/length,4);g.dispose();
            System.out.write(((DataBufferByte)frame.getRaster().getDataBuffer()).getData());
            mixer.fill(buffer,v.music(),.84f,.84f,.84f);
            for(int k=0;k<samples.capacity();k++){
                double x=i+k/(double)samples.capacity(),fade=Math.min(1,Math.min(x,(length-x)/5));
                samples.put(k,(short)(samples.get(k)*fade*.87));
            }
            pcm.write(buffer);
            if(i%25==0)System.err.println(number/25+" "+v.phase+" "+v.age+" "+v.paidCount);
            number++;root.update(40);
        }
    }
    public static void main(String[] args)throws Exception{
        new File("qa").mkdirs();
        try(var stream=new BufferedOutputStream(new FileOutputStream("qa/story.pcm"))){
            pcm=stream;
            take(5,1,143,"星祭りの晴れ着　♪ 星灯りの輪舞曲");
            take(6,4,80,"湯気の向こう　あと一つの鉱石");
            take(6,7,84,"曇ったゴーグルに、小さな星");
            take(7,0,105,"最後の一撃　七つの鉱石が揃うと…");
            take(7,1,110,"星降る秘湯　二人だけの休息");
            take(7,9,109,"ピッケ、前、見えてる？");
            take(10,10,190,"ただいま、星の街　そして再び星脈へ");
        }
        System.out.flush();
    }
}
