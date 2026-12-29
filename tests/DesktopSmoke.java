package vein;

import java.awt.*;
import java.util.function.BooleanSupplier;
import javax.swing.*;

// Requires a display. Exercise the actual entry point, EDT, timer and input.
public final class DesktopSmoke {
    static Desktop d;
    static JFrame f;
    static Robot r;
    static void expect(String id,BooleanSupplier test) throws Exception {
        long until=System.nanoTime()+9_000_000_000L;
        do {
            boolean[] ok={false};
            SwingUtilities.invokeAndWait(()->ok[0]=test.getAsBoolean());
            if(ok[0]){System.out.println(id+" OK");return;}
            Thread.sleep(60);
        }while(System.nanoTime()<until);
        throw new AssertionError(id);
    }
    static void key(int k){r.keyPress(k);r.keyRelease(k);}
    static void move(int x,int y)throws Exception{
        Point p=new Point();
        SwingUtilities.invokeAndWait(()->{
            Point o=d.getLocationOnScreen();
            p.setLocation(o.x+d.getWidth()/2+(x-840)*d.scale(),o.y+d.getHeight()/2+(y-540)*d.scale());
        });
        r.mouseMove(p.x,p.y);
    }
    static void click(int x,int y)throws Exception{move(x,y);r.mousePress(1024);r.mouseRelease(1024);}
    static long prev;
    public static void main(String[] args) throws Exception {
        Desktop.main(args);
        SwingUtilities.invokeAndWait(()->{
            f=(JFrame)Frame.getFrames()[0];d=(Desktop)f.getContentPane();prev=d.prev;
        });
        try{
            r=new Robot();r.setAutoDelay(70);
            expect("startup ticks",()->d.prev>prev && d.isShowing());
            r.waitForIdle();expect("window ready",()->f.isActive()&&d.isShowing());
            key(32);expect("notice blocks fire",()->d.show.notice!=null&&!d.model.auto);
            click(840,740);expect("notice accepted",()->d.show.notice==null&&!d.model.auto);
            click(831,1010);expect("sound popup",()->d.model.audio.open);
            move(1450,256);r.mousePress(1024);move(1280,256);r.mouseRelease(1024);
            expect("drag voice to zero",()->d.model.audio.get(0)==0&&d.model.audio.get(1)==75);
            click(1560,864);expect("reset levels",()->d.model.audio.get(0)==75);
            key(27);expect("close audio",()->!d.model.audio.open&&!d.model.checking);
            click(1060,1010);
            expect("click and auto fire",()->d.model.auto && d.model.board.shots>=2);
            key(32);expect("space stop",()->!d.model.auto);
            move(1430,850);r.mousePress(1024);move(1634,850);r.mouseRelease(1024);
            expect("slider drag",()->d.model.board.power==100);
            key('F');expect("zoom",()->d.show.cabinet.zoom);
            key('D');expect("menu",()->d.model.menu==1);
            key('T');expect("demo",()->d.model.view!=null && d.model.view.age>0);
            key(27);expect("leave demo",()->d.model.view==null);
            key('D');key('N');key('2');expect("Echo demo",()->d.model.view!=null&&d.model.view.mina.secret==Mina.ECHO);
            key(27);expect("return to table",()->d.model.view==null);
            key('D');key('G');expect("album",()->d.model.menu==3);
            key('Y');expect("seventh demo",()->d.model.view!=null&&d.model.view.chain==6);
            key(27);expect("demo no reward",()->d.model.view==null&&d.model.journal.unlocked==0);
            key(71);key(81);expect("Kroon via G Q",()->d.model.view!=null&&d.model.view.mineral);
            expect("gate open",()->d.model.active().phase==Machine.Phase.CHANCE);
            click(400,524);expect("click PUSH",()->d.model.active().rolling()&&d.model.active().presses==1);
            expect("promote",()->d.model.active().phase==Machine.Phase.PROMOTE);
            key(27);expect("exit Kroon",()->d.model.view==null);
            key(27);expect("receipt",()->d.model.checking);
            click(640,730);expect("resume",()->!d.model.checking);
            SwingUtilities.invokeAndWait(()->{f.setVisible(false);prev=d.prev;});
            Thread.sleep(300);expect("hidden",()->prev==d.prev);
            SwingUtilities.invokeAndWait(()->{f.setVisible(true);prev=d.prev;});
            expect("reshow",()->d.prev>prev);
            click(1450,980);expect("receipt click",()->d.model.checking);
            click(970,740);expect("quit",()->!f.isDisplayable());
        }finally{SwingUtilities.invokeAndWait(()->f.dispose());}
    }
}
