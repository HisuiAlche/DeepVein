package vein;
public class SoundCheck {
    public static void main(String[] args){
        long total=0;
        for(int n=0;n<Mina.END;n++){
            var mix=new Sfx.Mix(); mix.event(n);
            byte[] buffer=new byte[960];long energy=0;
            for(int i=0;i<500;i++){
                mix.fill(buffer,-1,0,.84f);
                for(int j=0;j<buffer.length;j+=2)energy+=Math.abs((int)(short)(buffer[j]&255|buffer[j+1]<<8));
            }
            if(energy<1000||!mix.voices.isEmpty())throw new AssertionError("cue "+n);
            total+=energy;
        }
        for(int j=0;j<4;j++){
            var b=Sfx.Bank.sample[j==3?Sfx.SYN-1:j];int seam=0;
            for(int ch=0;ch<2;ch++)seam=Math.max(seam,Math.abs(b[ch]-b[b.length-2+ch]));
            if(seam>6000)throw new AssertionError("loop "+j);
            System.out.printf("Track %d length %.1fs, seam delta %d%n",j,b.length/48000.,seam);
        }
        System.out.println("118 cues present; all released after playback. Composite absolute sample sum "+total);
    }
}
