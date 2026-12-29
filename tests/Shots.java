package vein;
import static vein.Machine.Phase.*;
import java.io.*;
import javax.imageio.ImageIO;
public class Shots {
 public static void main(String[] args)throws Exception{
   Machine m=new Machine(44);m.board=new Playfield(4);m.practice(64);
   Dashboard d=new Dashboard();d.render(m);
   m.ledger.reserve();m.stock.add(new Machine.Ticket(true,false,6,0,2,0,7,false,true,false,false,-1,0));
   m.start();m.queue();
   while(!m.collecting())Verify.step(m);
   d.render(m);int n=-1;
   while(m.collecting()){
    m.update(50);
    if(m.collecting()&&m.chapter()!=n&&m.pageTime>=2250){
     n=m.chapter();d.render(m);
     ImageIO.write(d.render(m),"png",new File("qa/r8-"+n+".png"));
     if(n==1){m.ask(true);ImageIO.write(d.render(m),"png",new File("qa/mid8.png"));m.ask(false);}
    }
   }
 }
}
