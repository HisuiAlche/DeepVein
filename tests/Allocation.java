package vein;
import java.util.*;
/** Run on both releases. 'challenge' includes any challenge. */
class Allocation{
 public static void main(String[] args){
    var m=new Machine(4406631);m.setting=6;
    Map<String,Integer> map=new TreeMap<>();int n=0;
    while(n<300000){
      var t=m.draw();if(!t.hit())continue;n++;
      m.run=t;m.plan();
      String path=m.battle?(m.late?"challengeWin":"challengeLoss"):t.upgrade()?"early":"direct";
      map.merge(t.digit()+","+(t.digit()==7||t.upgrade()&&!m.late?"super":m.big?"big":"normal")+","+path+","+Rules.rounds(t)+","+t.rushIn(),1,Integer::sum);
    }
    System.out.println("digit,notice,path,rounds,rush,count");
    map.forEach((k,val)->System.out.println(k+","+val));
 }
}
