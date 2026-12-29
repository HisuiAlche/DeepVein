package vein;
import java.awt.image.*;
import java.io.*;
import java.nio.*;
import static vein.Machine.Phase.*;
/** 1680x1080 dashboard, 25fps. The audio goes to qa/custom.pcm. */
class CustomFilm{
 public static void main(String[] args)throws Exception{
    new File("qa").mkdirs();
    var m=new Machine(51);m.mount();m.practice(100);
    var ui=new Dashboard();
    var mix=new Sfx.Mix();m.fx=mix::event;
    var f=new BufferedImage(1680,1080,BufferedImage.TYPE_3BYTE_BGR);
    var g=f.createGraphics();byte[] audio=new byte[3840];
    var data=ByteBuffer.wrap(audio).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
    ui.key(m,'C');
    int[] order={0,2,3,4,1,5},duration={82,81,94,94,143,92};
    int pos=0,age=-65;
    try(var out=new BufferedOutputStream(new FileOutputStream("qa/custom.pcm"))){
      while(pos<6){
        int k=order[pos];
        if(age==-55)ui.key(m,'1');
        if(age==-43)ui.key(m,'3');
        if(age==-37)ui.key(m,'3');
        if(age==-28)ui.key(m,'4');
        if(age==-16)ui.hover(1595,165+k*116);
        if(age==0){
            ui.down(m,1595,165+k*116);ui.up(m,1595,165+k*116);
            ui.hover(-1,-1);if(pos==2)ui.key(m,'F');if(pos==4)ui.key(m,'F');
        }
        var v=m.active();
        var image=ui.render(m);
        if(age==-10||age==14||age==54||age==120){
            javax.imageio.ImageIO.write(image,"png",new File("qa/c"+k+"-"+age+".png"));
        }
        g.drawImage(image,0,0,null);
        System.out.write(((DataBufferByte)f.getRaster().getDataBuffer()).getData());
        mix.fill(audio,v.music(),.84f,.84f,.84f);
        for(int j=0;j<data.capacity();j++)data.put(j,(short)(.88*data.get(j)*Math.min(1,(duration[pos]-age-j/(double)data.capacity())/7)));
        out.write(audio);m.update(40);
        if(++age>=duration[pos]){
            mix.event(-1);ui.key(m,27);ui.key(m,'C');age=-19;pos++;
        }
      }
    }
    g.dispose();System.out.flush();
 }
}
