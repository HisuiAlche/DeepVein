package vein;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

// Only clients attach a file. Demos share the local controls with the main machine.
final class SoundLevels {
    static final int VOICE=0, EFFECTS=1, MUSIC=2, DEFAULT=75;
    static final String[] KEYS={"voice","effects","bgm"};
    private final int[] values={DEFAULT,DEFAULT,DEFAULT};
    boolean muted,open,saveFailed;
    private Path path;
    long musicUntil;
    void preview(int bus){
        musicUntil=0;
        if(gain(bus)==0)return;
        if(bus==MUSIC)musicUntil=System.nanoTime()+4_000_000_000L;
        else Sfx.play(bus==VOICE?59:47);
    }
    void close(){open=false;musicUntil=0;}
    int get(int bus){return values[bus];}
    void set(int bus,int value){values[bus]=Math.min(100,Math.max(0,value));}
    void cycle(int bus){
        int v=values[bus];
        set(bus,v==100?0:25*(1+v/25));save();
    }
    void reset(){java.util.Arrays.fill(values,DEFAULT);muted=false;musicUntil=0;save();}
    void toggle(){muted=!muted;musicUntil=0;save();}
    float gain(int bus){
        if(muted)return 0;
        int v=get(bus),i=v/25;
        if(i==4)return Sfx.gain[4];
        return Sfx.gain[i]+(Sfx.gain[i+1]-Sfx.gain[i])*(v%25)/25f;
    }
    float ambient(){return Math.min(1f,gain(EFFECTS)/Sfx.gain[3]);}
    static SoundLevels load(Path path){
        var a=new SoundLevels();a.path=path;
        var p=new Properties();
        try(var in=Files.newInputStream(path)){
            p.load(in);
            for(int i=0;i<3;i++){
                try{a.set(i,Integer.parseInt(p.getProperty(KEYS[i],"75").trim()));}
                catch(NumberFormatException ignored){}
            }
            a.muted=Boolean.parseBoolean(p.getProperty("muted"));
        }catch(NoSuchFileException ignored){}
        catch(IOException|SecurityException|IllegalArgumentException e){a.saveFailed=true;}
        return a;
    }
    void save(){
        if(path==null)return;
        var p=new Properties();
        for(int i=0;i<3;i++)p.setProperty(KEYS[i],Integer.toString(values[i]));
        p.setProperty("muted",Boolean.toString(muted));
        try{
            Files.createDirectories(path.toAbsolutePath().getParent());
            try(var out=Files.newOutputStream(path)){p.store(out,"Deep Vein local audio");}
            saveFailed=false;
        }catch(IOException|SecurityException e){saveFailed=true;}
    }
}
