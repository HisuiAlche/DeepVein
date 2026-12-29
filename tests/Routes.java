package vein;
import static vein.Machine.Phase.*;
public class Routes {
 public static void main(String[] args){
  int n=Integer.parseInt(args[0]);
  for(int power:new int[]{5,30,55,75,100}){
   Playfield p=new Playfield();p.power=power;
   while(p.shots<n)p.step(.3,true,null);
   p.step(21,false,null);
   System.out.printf("power=%d shots=%d start=%d out=%d stuck=%d wheel=%d%n",power,p.shots,p.entries,p.outs,p.timeout,p.wheels[power>=75?1:0].touches);
   if(p.entries+p.outs!=p.shots)throw new AssertionError();
  }
  int fired=0,paid=0,bypass=0,closed=0,stuck=0;
  for(int i=0;i<n/100;i++){
   Machine m=Flow.chosen(5,true,false,7,false);m.board=new Playfield(i+4);
   while(m.phase!=ROUND)Verify.step(m);
   int steps=0;while(m.collecting()&&steps++<2800)m.update(50);
   var p=m.board;
   if(m.balls!=1500||p.prizes!=100||p.entries!=0||p.shots!=p.live.size()+p.outs+p.prizes)throw new AssertionError("payout");
   fired+=p.shots;paid+=p.prizes;bypass+=p.spills;closed+=p.closedPass;stuck+=p.timeout;
  }
  System.out.printf("right shots=%d paid=%d spill=%d shutter=%d in-flight=%d stuck=%d%n",fired,paid,bypass,closed,fired-paid-bypass-closed,stuck);
 }
}
