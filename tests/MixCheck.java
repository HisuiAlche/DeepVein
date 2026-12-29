package vein;
import java.io.*;
public class MixCheck {
 public static void main(String[] args)throws IOException{
    Machine m=new Machine(1);m.board=new Playfield(4);m.practice(100);
    m.ledger.reserve();
    m.stock.add(new Machine.Ticket(true,false,5,0,2,0,5,false,false,false,false,-1,1));
    m.start();
    while(m.phase!=Machine.Phase.WIN)Verify.step(m);
    var mx=new Sfx.Mix();m.fx=mx::event;
    byte[] buffer=new byte[960];int ticks=0;
    try(var file=new FileOutputStream("qa/bonus9.pcm")){
        while(m.busy()&&ticks++<5000){
            m.update(10);mx.fill(buffer,m.music(),.84f,.84f);file.write(buffer);
        }
    }
    if(m.heldBalls!=450||m.refund!=6||m.difference()!=375||m.spins!=1)throw new AssertionError("bad round");
    System.out.println("3R complete, captured 30, credited 450, refund 6, net +375 balls / +5 tokens. Mixer "+ticks+" ticks.");
 }
}
