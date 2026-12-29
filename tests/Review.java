package vein;
import java.awt.image.*;
import java.io.*;
import javax.imageio.ImageIO;
import static vein.Machine.Phase.*;
public final class Review {
    static void check(boolean ok,String hint){if(!ok)throw new AssertionError(hint);}
    static int pixel(BufferedImage frame,int x,int y){
        int q=frame.getRGB(x,y);return ((q>>16&255)*3+(q>>8&255)*6+(q&255))/10;
    }
    // Read the silhouette of the result indicator directly from the monochrome frame.
    static boolean success(BufferedImage frame){
        int cross=0,tick=0;
        for(int y=0;y<39;y++)for(int x=0;x<40;x++){
            int a=pixel(frame,355+x,96+y);
            if(a>125&&x<15&&y<13)cross++;
            if(a>125&&x<12&&y>=19&&y<=28)tick++;
        }
        check(Math.abs(cross-tick)>9,"ambiguous result "+cross+" "+tick);
        return tick>cross;
    }
    public static void main(String[] args)throws Exception{
        new File("qa").mkdirs(); int count=0; Show sh=new Show();
        for(int r=0;r<15;r++)for(int trial=0;trial<2;trial++){
            Machine a=new Machine(7);boolean hit=trial==1;
            a.menu=1;sh.render(a);
            sh.click(a,hit?610:790,105);
            sh.click(a,150+r%3*322,173+r/3*60);
            Machine v=a.view;check(v!=null&&v.run.route()==r&&v.run.hit()==hit,"gallery");
            while(v.phase!=DECIDE){v.tick(v.span-v.age);}
            for(double p:new double[]{.58,.76,.93}){
                v.tick(Math.round(p*v.span)-v.age);
                BufferedImage img=new Show().render(a);
                if(p==.76)ImageIO.write(img,"png",new File("qa/"+String.format("%02d-%d",r,trial)+".png"));
                check(success(img)==hit,"wrong silhouette "+r);count++;
            }
            v.tick(v.span-v.age);check(v.phase==SETTLE,"no reveal");
            v.tick(v.span-v.age);check(v.phase==(hit?WIN:MISS),"stop");
            check((v.digits[1]==v.digits[0])==hit,"matching digits");
            if(r==3){v.tick(1100);ImageIO.write(new Show().render(a),"png",new File("qa/end"+trial+".png"));}
        }
        System.out.println("15 routes, success/failure, 3 timings each: "+count+" monochrome result marks verified from rendered pixels. Final phase and symbols agree.");
    }
}
