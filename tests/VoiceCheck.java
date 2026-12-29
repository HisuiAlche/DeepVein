package vein;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.HexFormat;
public final class VoiceCheck {
    public static void main(String[] args)throws Exception{
        Path dir=Files.createDirectories(Path.of(args[0]));
        byte[] b=new byte[960];
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        for(int i=0;i<49;i++){
            var mix=new Sfx.Mix();mix.event(i);
            for(int t=0;t<320;t++){mix.fill(b,i%3,.84f,.84f);hash.update(b);}
        }
        Files.writeString(dir.resolve("backing.sha"),HexFormat.of().formatHex(hash.digest()));
        for(int i=0;i<Mina.COUNT;i++)for(int mode=0;mode<3;mode++){
            var mix=new Sfx.Mix();mix.event(49+i);
            float gain=Sfx.gain[mode==0?3:4];
            try(OutputStream w=new BufferedOutputStream(Files.newOutputStream(dir.resolve(i+"-"+mode+".pcm")))){
                for(int t=0;t<450;t++){
                    if(mode==2 && t==51){mix.event(43);mix.event(48);}
                    if(mode==2 && t==80)mix.event(44);
                    if(mode==2 && t==142)mix.event(6);
                    mix.fill(b,mode==2?2:-1,gain,gain);w.write(b);
                }
                if(!mix.voices.isEmpty())throw new AssertionError("unfinished "+i);
            }
        }
        System.out.println("69 voices x default, maximum and maximum with jackpot cues OK");
    }
}
