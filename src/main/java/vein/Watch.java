package vein;

import java.util.ArrayList;

/** Low-rate room messages: position, one public phase, and up to four effect ids.
 * No cabinet snapshot, UI text, rolled results, clock or ball coordinates. */
final class Watch<T>{
    static final int OFF=0,PLAY=1,REACH=2,WIN=3,RUSH=4;
    static final int BYTES=13;
    final ArrayList<T> viewers=new ArrayList<>();
    int last,effects,nextScan,nextSend,refresh;
    static int scene(Machine m,boolean live){
        if(!live)return OFF;
        return switch(m.phase){
            case WIN,ANNOUNCE,AIM,ROUND,BONUS,DUEL,SWING,CHANCE,IMPACT,PROMOTE,DEFEAT->WIN;
            case REACH,PAUSE,BRANCH,TITLE,ACTION,CUT,PUSH,DECIDE,REVIVE,STRIKE->REACH;
            case ENTER->RUSH;
            default->m.high()?RUSH:PLAY;
        };
    }
    boolean due(int state,int[] cues,int tick){
        if(state==OFF){
            boolean send=last!=OFF;
            last=OFF;effects=0;nextScan=nextSend=tick;
            return send;
        }
        for(int raw:cues){
            int id=raw-1;
            if(!Sfx.audibleNearby(id))continue;
            if(id==39)effects=0;
            if(id>=40&&id<=42&&((effects&255)==raw||((effects>>>8)&255)==raw))continue;
            if((effects&255)==0)effects=raw;
            else if((effects&65280)==0)effects|=raw<<8;
            else if((effects&16711680)==0)effects|=raw<<16;
            else if((effects>>>24)==0||id<40||id>42)effects=(effects&0xffffff)|(raw<<24);
        }
        if(tick<nextSend||last==state&&effects==0&&tick<refresh)return false;
        last=state;nextSend=tick+Rules.guestPeriod;
        // A slow refresh covers players entering or resuming after a screen was closed.
        refresh=tick+20;
        return true;
    }
    boolean scan(int tick){
        if(tick<nextScan)return false;
        nextScan=tick+10;viewers.clear();return true;
    }
    void clear(){effects=0;}
}
