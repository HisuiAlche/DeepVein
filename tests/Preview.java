package vein;
import java.io.*;
import java.awt.*;
import java.awt.image.*;
import static vein.Machine.Phase.*;
public class Preview {
    static final Dashboard ui=new Dashboard();
    static final Machine m=new Machine(14);
    static final Sfx.Mix mix=new Sfx.Mix();
    static final int FPS=20;
    static final byte[] pcm=new byte[4*Sfx.RATE/FPS],rgb=new byte[Dashboard.WIDTH*Dashboard.HEIGHT*3];
    static OutputStream audio;
    static int x=1030,y=1010;
    static Machine.Phase prev;
    static int clock;
    static boolean click;
    static void frame()throws Exception{
        if(prev!=m.phase){prev=m.phase;System.err.printf("%.2f %s%n",clock/(double)FPS,prev);}
        var f=ui.render(m);
        Graphics2D g=f.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x112033));g.setStroke(new BasicStroke(5));g.drawOval(x-17,y-17,34,34);
        g.setColor(click?Color.YELLOW:Color.WHITE);g.setStroke(new BasicStroke(3));g.drawOval(x-17,y-17,34,34);
        if(click)g.fillOval(x-9,y-9,18,18);g.dispose();
        int k=0;
        for(int v:((DataBufferInt)f.getRaster().getDataBuffer()).getData()){
            rgb[k++]=(byte)(v>>16);rgb[k++]=(byte)(v>>8);rgb[k++]=(byte)v;
        }
        System.out.write(rgb);mix.fill(pcm,m.checking?-1:m.music(),.7f,.85f);audio.write(pcm);
        clock++;m.update(1000./FPS);
    }
    static void frames(int n)throws Exception{for(int i=0;i<n;i++)frame();}
    static void point(int a,int b){x=a;y=b;ui.hover(x,y);}
    static void tap(int a,int b)throws Exception{
        point(a,b);click=true;ui.down(m,x,y);frames(3);ui.up(m,x,y);click=false;
    }
    public static void main(String[] args)throws Exception{
        audio=new BufferedOutputStream(new FileOutputStream("qa/round9.pcm"));
        m.board=new Playfield(4);m.practice(64);m.fx=mix::event;
        m.stage=0;
        point(1550,912);frames(23);
        m.ledger.reserve();m.stock.add(new Machine.Ticket(true,false,5,0,2,0,5,false,false,false,false,-1,1));
        m.start();m.queue();
        while(m.phase!=PUSH)Verify.step(m);
        mix.event(-1);mix.event(13);
        while(!m.collecting()){
            if(m.phase==PUSH&&m.age>=1150&&!m.pressed){tap(640,405);point(1200,611);}
            frame();
        }
        while(m.collecting()){
            if(m.chapter()==1&&!ui.cabinet.zoom)ui.key(m,'F');
            if(m.chapter()==2&&ui.cabinet.zoom)ui.key(m,'F');
            frame();
        }
        frames(25);tap(1455,1006);point(1550,912);frames(70);
        audio.close();System.out.flush();
    }
}
