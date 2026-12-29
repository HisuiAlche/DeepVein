package vein;
import java.io.File;
import javax.imageio.ImageIO;
class Frames {
 public static void main(String[] args)throws Exception {
    Machine m=new Machine(6513);Show s=new Show();
    for(int i=0;i<7;i++){m.stage=i;ImageIO.write(s.render(m),"png",new File("work/land"+i+".png"));}
    m.stage=0;m.open(1);ImageIO.write(s.render(m),"png",new File("work/menu.png"));m.open(0);
    for(int j=0;j<21;j++){
        m.showcase(j); Machine v=m.view; Machine.Phase last=null;
        for(int k=0;k<500&&v.busy();k++){
            v.tick(62);
            if(last!=v.phase&&v.p()>.57){last=v.phase;
                if(j==14||v.phase==Machine.Phase.ACTION)ImageIO.write(s.render(m),"png",new File("work/"+j+v.phase+".png"));}
        }
    }
 }
}
