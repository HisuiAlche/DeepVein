package vein;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static vein.Machine.Phase.*;

/** Only the server and standalone play call award. Client copies are cosmetic. */
final class Journal {
    static final int GATE_MS=5000;
    static final int ALL=(1<<10)-1;
    int unlocked,episode,record,tableBest,tableWins;
    int recent,older;
    Path profile,history;
    boolean failed,server,preview,readOnly,achievements=true;
    final Random stories;
    Journal(long seed){stories=new Random(seed^0x736576656eL);}
    static int[] read(Path p){
        int[] values=new int[2];
        if(p!=null&&Files.isRegularFile(p))try{
            String[] s=Files.readString(p).trim().split(" ");
            for(int i=0;i<Math.min(s.length,2);i++)values[i]=Math.max(0,Integer.parseInt(s[i]));
        }catch(Exception e){System.err.println("Deep Vein: unreadable record "+p);}
        return values;
    }
    void store(Path p,int a,int b){
        if(p==null)return;
        try{
            Files.createDirectories(p.getParent());
            Path tmp=Files.createTempFile(p.getParent(),"dv-",".tmp");
            try{
                Files.writeString(tmp,a+" "+b+"\n",StandardCharsets.UTF_8);
                try{Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
                catch(AtomicMoveNotSupportedException ex){Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING);}
            }finally{Files.deleteIfExists(tmp);}
        }catch(Exception e){failed=true;System.err.println("Deep Vein: cannot save "+p);}
    }
    void load(Path p){
        profile=p;var values=read(p);unlocked=values[0]&ALL;record=values[1];
    }
    void attach(Path world,UUID user,String dimension,long pos){
        server=true;
        var base=world.resolve("data/deepvein");
        load(base.resolve("players/"+user+".txt"));
        UUID key=UUID.nameUUIDFromBytes(dimension.getBytes(StandardCharsets.UTF_8));
        history=base.resolve("tables/"+key+"_"+Long.toUnsignedString(pos)+".txt");
        var t=read(history);tableWins=t[0];tableBest=t[1];
    }
    void client(UUID user){
        readOnly=true;
        load(Path.of(System.getProperty("user.home"),".deepvein","album",user+".txt"));
    }
    void mirror(int mask){
        if(profile!=null&&!server&&(mask&~unlocked)!=0){
            unlocked|=mask&ALL;record=Math.max(record,Integer.bitCount(unlocked));
            store(profile,unlocked,record);
        }
    }
    int select(int chain){
        int candidate=chain;
        if(chain>10)do{
            int r=stories.nextInt(100);
            candidate=r<8?13:r<40?11:r<65?12:2+stories.nextInt(8);
        }while(candidate==recent||candidate==older);
        older=recent;recent=candidate;
        return candidate;
    }
    void award(Machine m){
        episode=select(m.chain);
        if(m.demo||m.remote!=null||m.compare||readOnly||(!server&&!m.freePlay))return;
        int seen=unlocked|((1<<Math.min(m.chain,10))-1);
        if(seen!=unlocked||achievements&&m.chain>record){
            if(achievements)record=Math.max(record,m.chain);
            unlocked=seen;
            store(profile,unlocked,record);
        }
        if(server){tableWins++;tableBest=Math.max(tableBest,m.chain);store(history,tableWins,tableBest);}
    }
    int cue(int round){
        return switch(episode){
            case 2 -> round==1?56:round==6?3:-1;
            case 3 -> round==2?58:round==3?57:-1;
            case 4 -> round==2?59:round==9?8:-1;
            case 5 -> round==1?60:-1;
            case 6 -> round==4?61:round==7?62:-1;
            case 7 -> round==1?63:round==9?64:-1;
            case 8 -> round==1?65:-1;
            case 9 -> round==5?66:-1;
            case 10 -> round==5?67:round==10?68:-1;
            case 11 -> round==1?8:-1;
            case 12 -> round==3?7:-1;
            case 13 -> round==5?53:-1;
            default -> -1;
        };
    }
    static int lit(Machine m){
        if(m.phase==WIN&&m.chain==7&&m.age<360)return 6;
        return Math.min(7,m.chain);
    }
    static boolean seventh(Machine m){return m.phase==WIN&&m.chain==7;}
    static void demo(Machine root,int chain,boolean win,boolean finalSpin){
        root.menu=0;root.exhibit=null;
        Machine v=new Machine(812+chain);root.view=v;
        v.audio=root.audio;v.fx=root.fx;v.allowAudio=root.allowAudio;
        v.demo=true;v.journal.preview=true;v.stage=6;v.prior=6;v.left=finalSpin?1:5;
        v.chain=chain-1;v.journal.episode=v.chain;
        v.run=new Machine.Ticket(win,true,14,3,2,0,5,false,true,false,false,-1,8);
        // The final-spin previews demonstrate the complete, long ST call.
        if(finalSpin)v.mina.last[Mina.FINAL_CALL]=Mina.FINAL_CALL+1;
        v.compose();
        if(!finalSpin){
            while(v.film.getFirst().phase()!=STRIKE)v.film.removeFirst();v.advance();
        }
    }
}
