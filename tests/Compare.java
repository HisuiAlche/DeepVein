package vein;
import java.io.*;
// Run with either build on the classpath to compare the exact same mixer events.
public class Compare {
    public static void main(String[] args)throws Exception{
        for(int id:new int[]{23,47,48}){
            var mix=new Sfx.Mix();
            mix.event(id);
            try(var out=new BufferedOutputStream(new FileOutputStream(args[0]+id+".pcm"))){
                byte[] data=new byte[960];
                for(int i=0;i<190;i++){
                    mix.fill(data,-1,0,.84f);out.write(data);
                }
                if(!mix.voices.isEmpty())throw new AssertionError("Cue did not end "+id);
            }
        }
    }
}
