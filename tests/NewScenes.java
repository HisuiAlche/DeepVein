package vein;
import java.io.*;
import javax.imageio.ImageIO;
import static vein.Machine.Phase.*;
public class NewScenes {
 public static void main(String[] args)throws Exception{
    new File("previews").mkdirs();
    Machine m=new Machine(15);m.mount();m.practice(100);m.clock=1.81;
    Dashboard d=new Dashboard();
    m.run=new Machine.Ticket(true,false,6,0,3,0,5,false,true,true,false,-1,8);
    m.target=30;m.paidCount=30;m.bonusPaid=450;
    for(int i=0;i<14;i++){
      m.phase=new Machine.Phase[]{ANNOUNCE,ANNOUNCE,ANNOUNCE,AIM,DUEL,DUEL,DUEL,SWING,CHANCE,PROMOTE,DEFEAT,ROUND,IDLE,IDLE}[i];
      m.enemy=Math.floorMod(i-4,3);m.big=i==1;m.target=i==2||i==9||i==11?100:30;
      m.paidCount=i<4||i>=12?0:30;m.bonusPaid=m.paidCount*15;m.pageTime=800;m.age=1250;m.span=2400;
      m.menu=i==12?1:0;
      if(i==13){m.board.wings=1;ImageIO.write(d.render(m),"png",new File("previews/13.png"));continue;}
      Show show=new Show();ImageIO.write(show.render(m),"png",new File("previews/"+i+".png"));
    }
 }
}
