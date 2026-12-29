package vein;
import java.util.*;
import static vein.Machine.Phase.*;
public class Audit {
 static int checks,st,mixed,shows;
 static void ok(boolean yes,String msg){if(!yes)throw new AssertionError(msg);}
 static void inspect(Machine m,Economy.Account w,int initial,int bet){
  m.refresh();checks++;
  var b=m.ledger;
  int qty=m.stock.size()+m.parked.size();
  ok(m.pending==bet*qty && m.tokenReserved()>=0,"count");
  ok(m.heldBalls==b.held,"server credit");ok(m.bankReserved%m.unit==0&&m.heldBalls>=0,"balance");
  ok(m.heldBalls+m.bankReserved+(m.invested-m.tokenReserved())*(-m.unit)/bet==m.difference(),"display conservation "+m.phase);
  int total=m.heldBalls+m.bankReserved+m.uncredited();
  ok(total%m.unit==0&&total/m.unit*bet+m.tokenReserved()==m.refund,"exchange");
  ok(m.refund==b.due()-((b.remaining-m.uncredited())/m.unit)*bet,"settlement preview");
  ok(initial-w.credit==m.invested,"wallet");
  ok(m.difference()==m.balls-m.spins*m.unit,"net");
  if(!m.parked.isEmpty()&&m.high())st++;
  if(m.tokenReserved()>0&&m.bankReserved>0)mixed++;
  if(checks%13==1){
   var packet=RelayState.capture(m,true,new int[]{50,59});ok(RelayState.valid(packet),"packet");
   Machine copy=new Machine(1);copy.mount();RelayState.apply(packet,copy);
   ok(m.unit==copy.unit&&m.difference()==copy.difference()&&copy.refund==m.refund&&copy.uncredited()==m.uncredited()&&copy.tokenReserved()==m.tokenReserved()&&copy.unknown()==m.unknown()&&m.page()==copy.page(),"remote");
   shows++;
  }
 }
 public static void main(String[] args){
  for(int unit:new int[]{50,75,150})for(int bet:Rules.BETS)for(int trial=0;trial<200;trial++){
   int start=bet*80;Economy.Account wallet=new Economy.Account(start);
   Machine m=wallet.machine(bet,trial+1);m.unit=unit;m.ledger=new Rules.Ledger(bet,unit,wallet::take,n->wallet.credit+=n);m.board=new Playfield();m.balance=start;
   boolean ten=trial%2==1;
   m.ledger.reserve();m.stock.add(new Machine.Ticket(true,false,6,0,3,0,ten?7:3,false,true,false,false,-1,0));m.start();
   int steps=0;
   while(steps++<trial+42){
    if(m.stock.size()<m.capacity())m.queue();
    if(!m.busy()){if(m.stock.size()==0)break;m.start();}
    inspect(m,wallet,start,bet);
    if(m.collecting())m.award();else Verify.step(m);
   }
   inspect(m,wallet,start,bet);
   long actual=m.ledger.due();m.ledger.close();m.ledger.close();
   ok(wallet.credit==start+actual-m.invested,"double pay");
  }
  ok(st>0&&mixed>0,"no coverage");
  System.out.printf("Balance checks %d / parked %d / mixed sources %d / replicated views %d OK%n",checks,st,mixed,shows);
 }
}
