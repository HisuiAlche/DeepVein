package vein;

import java.awt.*;
import static java.lang.Math.*;

/** Local viewer. Rewards can only be recorded in the original machine. */
final class Album extends Art {
    static final int[] NUMBER={2,3,4,5,6,7,8,9,10};
    static final int[][] VOICES={{56},{58,57},{59},{60},{61,62},{63,64},{65},{66},{67,68}};
    static final int[] CG={-1,0,-1,1,-1,2,-1,-1,3};
    double time;
    int index,take;
    boolean song,full,festival;
    void festival(Machine m){
        if(m.menu!=3)open(m);
        else if(m.allowAudio)Sfx.stop();
        festival=song=true;full=false;time=0;
    }
    boolean unlocked(Machine m,int i){return (m.journal.unlocked&(1<<(NUMBER[i]-1)))!=0;}
    void open(Machine m){
        m.open(3);time=0;festival=full=song=false;take=0;
        if(m.allowAudio)Sfx.stop();
    }
    void select(Machine m,int i){
        index=Math.floorMod(i,9);take=0;full=song=false;
        if(m.allowAudio)Sfx.stop();
    }
    void key(Machine m,int k){
        if(festival){
            if(k=='B'){song=!song;return;}
            if(k==27||k=='G'||k=='D'||k=='F'||k==10||k==32){
                festival=song=false;if(m.allowAudio)Sfx.stop();
            }
            return;
        }
        if(k=='F'){festival(m);return;}
        if(k==27||k=='D'||k=='G'){
            if(full){full=false;return;}
            song=false;if(m.allowAudio)Sfx.stop();m.open(k==27?0:1);return;
        }
        if(k==37||k==38||k==39||k==40){select(m,index+(k==37?-1:k==39?1:k==38?-3:3));return;}
        if(k>='1'&&k<='9'){select(m,k-'1');return;}
        if(k=='Y'||k=='H'||k=='K'){
            song=false;if(m.allowAudio)Sfx.stop();
            Journal.demo(m,k=='K'?10:7,k!='H',k!='K');return;
        }
        if(!full&&"ZQWE".indexOf(k)>=0){
            song=false;if(m.allowAudio)Sfx.stop();
            m.bowlDemo("ZQWE".indexOf(k));return;
        }
        if(!unlocked(m,index))return;
        if(k=='P'){int[] v=VOICES[index];m.sound(Mina.FIRST+v[take]);take=(take+1)%v.length;}
        if(k=='B'&&index==3)song=!song;
        if((k==10||k==32)&&CG[index]>=0)full=!full;
    }
    void click(Machine m,int x,int y){
        if(festival){key(m,x>=846&&y>=652?'B':27);return;}
        if(full){full=false;return;}
        if(x>918&&y<132){key(m,27);return;}
        if(y<133&&x<265){key(m,'D');return;}
        if(y>=139&&y<332&&x>=99&&x<1059){select(m,(x-99)/320+3*((y-139)/65));return;}
        if(y>=348&&y<534&&x>=109&&x<411)key(m,10);
        if(y>=468&&y<=526){if(x>=440&&x<699)key(m,'P');else if(x>=700)key(m,'B');}
        if(y>=570&&y<613&&x>=99&&x<1059&&(x-99)%240<229)key(m,"FYHK".charAt((x-99)/240));
        if(y>=619&&y<662&&x>=99&&x<1059&&(x-99)%240<229)key(m,"ZQWE".charAt((x-99)/240));
    }
    void button(int x,int y,int w,int h,String name,int c){
        plate(x,y,w,h,c,blend(c,INK,.85));text(name,x+w/2,y+h/2,20,c);
    }
    void render(Show ui){
        Machine m=ui.root;g=ui.g;var scene=ui.chapters;scene.g=g;
        if(festival){
            fade(0,0,W,H,0x171735,0x08132a);
            scene.cg(1,84,0,984,656);
            for(int i=0;i<12;i++){
                int x=i%2==0?42:1110,y=(int)((i/2*114+time*18)%658);
                int r=4+(int)(3*(1+sin(time*2+i)));
                glow(x,y,32,GOLD);shine(x,y,r,i%2==0?GOLD:MINT);
            }
            box(0,655,W,2,GOLD);
            text(Lang.get("album.festival_dress"),171,687,27,GOLD);
            text(Lang.get("album.starlight_waltz"),458,687,23,WHITE);
            text(Lang.get("album.click_to_return"),717,688,19,GRAY);
            button(855,664,278,46,song?Lang.get("album.stop_b"):Lang.get("album.listen_b"),MINT);
            return;
        }
        int n=NUMBER[index];boolean ok=unlocked(m,index);
        if(full&&ok&&CG[index]>=0){
            box(0,0,W,H,INK);scene.cg(CG[index],64,0,1024,682);
            text(Lang.local(Chapters.NAME[n])+Lang.get("album.click_to_return_5"),576,700,19,GOLD);return;
        }
        veil(0,0,W,H,INK,202);plate(67,56,1018,636,0x5181a1,0x09182b);
        button(95,77,166,44,Lang.get("album.scenes_d"),MINT);
        text(Lang.get("album.starlight_collection"),550,97,32,GOLD);
        int unlocked=0;for(int i=0;i<9;i++)if(unlocked(m,i))unlocked++;
        text(unlocked+" / 9",890,98,24,MINT);text("×",1020,96,37,WHITE);
        for(int i=0;i<9;i++){
            int x=99+i%3*320,y=139+i/3*65;
            boolean on=unlocked(m,i);
            int color=i==index?GOLD:on?MINT:0x8399b4;
            plate(x,y,309,56,color,i==index?0x534122:0x102743);
            gem(x+25,y+27,13,on?color:0x243447);label(NUMBER[i]+Lang.get("album.wins"),x+47,y+28,20,color,false);
            label(on?Lang.local(Chapters.NAME[NUMBER[i]]):"？？？",x+107,y+28,18,on?WHITE:GRAY,false);
        }
        plate(99,342,949,194,0x385777,0x071321);
        if(ok&&CG[index]>=0){
            scene.cg(CG[index],111,351,301,174);
            veil(111,492,301,33,INK,195);text(Lang.get("album.zoom_enter"),260,508,17,WHITE);
        }else if(ok){
            bot(252,503,3.0,time,false);glow(260,401,69,MINT);
        }else{
            glow(260,432,102,0x7086af);
            box(218,424,84,76,INK);box(192,382,136,70,INK);box(213,357,93,46,INK);box(182,383,157,12,INK);
            text("？",260,432,45,GRAY);
        }
        label(ok?Lang.local(Chapters.NAME[n]):n+Lang.get("album.wins_to_unlock"),442,387,30,ok?GOLD:GRAY,false);
        String info=ok?(index==3?Lang.get("album.outfit_music_starlight_waltz"):Lang.get("album.voices")+VOICES[index].length+Lang.get("album.clips")+(CG[index]>=0?Lang.get("album.artwork"):"")):Lang.get("album.chain")+n+Lang.get("album.wins_in_live_play");
        label(info,442,436,23,WHITE,false);
        if(ok){
            button(442,469,246,47,Lang.get("album.listen_p")+(take+1)+"/"+VOICES[index].length,MINT);
            if(index==3)button(706,469,306,47,song?Lang.get("album.stop_b_18"):Lang.get("album.play_b"),GOLD);
        }else label(Lang.get("album.demos_do_not_unlock_rewards"),442,493,20,GRAY,false);
        text(Lang.get("album.preview_no_records_or_payouts"),576,557,18,GRAY);
        String[] demo={Lang.get("album.festival_f"),Lang.get("album.7_wins_y"),Lang.get("album.end_at_6_h"),Lang.get("album.10_wins_k")};
        for(int i=0;i<4;i++)button(99+i*240,570,229,43,demo[i],i==0?MINT:i==2?BLUE:GOLD);
        String[] bowls={Lang.get("album.direct_v_z"),Lang.get("album.rim_to_v_q"),Lang.get("album.miss_to_st_w"),Lang.get("album.miss_to_base_e")};
        for(int i=0;i<4;i++)button(99+i*240,619,229,43,bowls[i],i<2?GOLD:BLUE);
        text(m.journal.failed?Lang.get("album.save_failed_check_folder_access"):Lang.get("album.bottom_row_v_bowl_esc"),576,680,16,m.journal.failed?RED:GRAY);
    }
}
