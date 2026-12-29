package vein;
import java.util.*;
class VoiceSafety {
    static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    public static void main(String[] args){
        final int base=Sfx.GUIDE;
        for(int i=0;i<Mina.COUNT;i++){
            var pcm=Sfx.Bank.sample[base+i];
            check(Math.abs(pcm.length/48.0-Mina.MS[i])<1.1,"length "+i);
            check(!Mina.SUB[i].equals("…")&&!Mina.SUB[i].isBlank(),"caption "+i);
        }
        var mix=new Sfx.Mix();
        mix.event(63);mix.fill(new byte[24000],0,.84f,.84f,.84f);
        check(mix.bed<.5f,"duck");
        mix.fill(new byte[192000],0,.84f,.84f,.84f);
        check(mix.bed>.97f,"restore");
        var bank=Sfx.Bank.sample;
        var saved=bank.clone();
        try{
            int missing=base+14;
            bank[missing]=new short[0];mix=new Sfx.Mix();mix.event(63);
            check(mix.voices.size()==1&&mix.voices.get(0).data==bank[missing+1],"fallback");
            for(int i=0;i<Mina.COUNT;i++)bank[base+i]=new short[0];
            mix=new Sfx.Mix();
            for(int i=0;i<Mina.COUNT;i++)mix.event(Mina.FIRST+i);
            check(mix.voices.isEmpty()&&mix.duck==0,"missing voice");
            mix.event(30);byte[] buf=new byte[4800];mix.fill(buf,-1,0,.84f,0);
            check(!Arrays.equals(buf,new byte[4800]),"mechanics");
        }finally{System.arraycopy(saved,0,bank,0,bank.length);}
        var m=new Machine(2);m.mount();m.practice(100);m.speed=2;m.showcase(28);
        check(m.view.speed==0&&m.speed==2,"demo speed");
        int[] snap=RelayState.capture(m,true,new int[0]);
        check(RelayState.valid(snap),"snapshot");
        snap[18]|=127<<10;check(!RelayState.valid(snap),"bad index");
        System.out.println("69 lengths and captions, duck/recovery, missing files, demo speed and slot bounds OK");
    }
}
