package vein;
import java.nio.file.*;
import java.util.*;
import static vein.SoundLevels.*;
final class AudioTest {
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    static byte[] render(int id,int track,float volume,float effects,float voice){
        var mix=new Sfx.Mix();
        if(id>=0)mix.event(id);
        byte[] b=new byte[Sfx.RATE*4];mix.fill(b,track,volume,effects,voice);return b;
    }
    static void mixer(){
        byte[] zero=new byte[4*Sfx.RATE];
        for(int i=0;i<Mina.END;i++){
            boolean guide=i>=49;
            check(!Arrays.equals(zero,render(i,-1,0,guide?0:1,guide?1:0)),"silent "+i);
            check(Arrays.equals(zero,render(i,-1,0,guide?1:0,guide?0:1)),"crossfeed "+i);
        }
        for(int t=0;t<4;t++){
            byte[] bg=render(-1,t,.8f,0,0);
            check(!Arrays.equals(bg,zero)&&Arrays.equals(zero,render(-1,t,0,1,1)),"BGM");
            check(Arrays.equals(bg,render(59,t,.8f,1,0)),"muted voice ducked BGM");
        }
        System.out.println("69 voices, 49 effects, 4 BGM tracks, solo and isolation OK");
    }
    static void network(){
        Machine m=new Machine(87);m.mount();m.auto=true;
        Sfx.running=true;
        try{
            for(int i=0;i<Mina.END;i++){
                int[] own=RelayState.capture(m,true,new int[]{i+1,42,60,49,63,0});
                int[] g=RelayState.spectator(own);
                check(RelayState.valid(g)&&g[48]==-1&&g[49]==(i<49?i+1:0)&&g[50]==42&&g[51]==0&&g[52]==49&&g[53]==0,"guest cue "+i);
                check(own[48]==0&&own[49]==i+1&&own[53]==63,"owner");
                var legacy=new ArrayDeque<Integer>(List.of(i,41,59,48,62));
                Sfx.commands.clear();Sfx.nearby(.08f,legacy);
                check(Sfx.track==-1&&Sfx.voice==0&&Sfx.music==0&&Sfx.effects==.08f&&legacy.isEmpty(),"mix");
                check(List.copyOf(Sfx.commands).equals(i<49?List.of(i,41,48):List.of(41,48)),"legacy "+i);
            }
            Sfx.commands.clear();m.allowAudio=true;m.audio.set(EFFECTS,0);m.playLocal(49);m.playLocal(41);
            check(Sfx.commands.remove()==49&&Sfx.commands.isEmpty(),"owner voice");
            m.audio.set(EFFECTS,75);m.audio.set(VOICE,0);m.playLocal(62);m.playLocal(40);
            check(Sfx.commands.remove()==40&&Sfx.commands.isEmpty(),"owner effect");
            m.audio.muted=true;m.ambience();check(Sfx.voice==0&&Sfx.music==0&&Sfx.effects==0&&m.audio.ambient()==0,"mute");
        }finally{Sfx.running=false;Sfx.stop();}
        System.out.println("Guest server filter, old-server playback filter, private audio and mute OK");
    }
    static void click(Dashboard d,Machine m,int x,int y){d.down(m,x,y);d.up(m,x,y);}
    static void panel()throws Exception{
        var d=new Dashboard();var m=new Machine(11);m.mount();m.practice(50);
        var dir=Files.createTempDirectory("deepvein-audio");var file=dir.resolve("test.properties");
        m.audio=SoundLevels.load(file);
        List<Integer> msg=new ArrayList<>();m.remote=msg::add;
        click(d,m,832,1004);check(m.audio.open,"open");
        int power=m.board.power;
        for(int i=0;i<3;i++){
            int y=d.barY(i);d.down(m,1500,y);d.move(m,1200,y);d.up(m,1292+163*i,y);
            check(m.audio.get(i)==50*i,"drag "+i);
        }
        check(SoundLevels.load(file).get(MUSIC)==100&&SoundLevels.load(file).get(EFFECTS)==50,"reload");
        click(d,m,1340,867);check(SoundLevels.load(file).muted,"muted");
        click(d,m,1510,867);check(!m.audio.muted&&m.audio.get(VOICE)==75,"reset");
        d.key(m,27);check(!m.audio.open&&!m.checking&&msg.isEmpty()&&m.board.power==power,"isolated");
        d.key(m,'F');click(d,m,830,833);check(m.audio.open,"zoom");
        m.phase=Machine.Phase.PUSH;click(d,m,624,400);
        check(msg.equals(List.of(Wire.PUSH_ONLY)),"PUSH with panel");
        m.phase=Machine.Phase.IDLE;m.remote=null;d.key(m,'L');d.key(m,'S');
        click(d,m,607,586);check(m.audio.open,"settings");d.key(m,27);d.key(m,27);
        m.showcase(26);check(m.view.audio==m.audio,"demo audio");
        Files.delete(file);Files.delete(dir);
        System.out.println("Seat and free panel, zoom, drag, PUSH, demos and persisted levels OK");
    }
    public static void main(String[] args)throws Exception{mixer();network();panel();}
}
