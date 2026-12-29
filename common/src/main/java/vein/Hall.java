package vein;

/** Counters live on the base block, not the removable display. */
final class Hall {
    static final int LIMIT=72,FIRST=16,FORMAT=1501;
    long spins,normal,initial,wins,net;
    int current,best,head,len;
    // Counts started draws, including ST. Total spins and payouts never reset on a win.
    // A negative wire value is a lower bound when importing a truncated history.
    private static final int CAP=99_999_999;
    private int since;
    private boolean lowerBound;
    int gap(){return lowerBound?-since:since;}
    static String display(int gap){return Math.abs(gap)+(gap<0?"+":"");}
    int todayGap(){return days==null?gap():days.window[0].gap();}
    boolean signal;
    private final int[] delta=new int[LIMIT];
    private boolean pending,reported;
    BusinessDays days;
    Runnable dirty=()->{};
    void begin(boolean rush,int unit){
        if(days!=null)days.begin(rush,unit);
        if(since<CAP)since++;else lowerBound=true;
        spins++;if(!rush)normal++;
        net-=unit;delta[head]=-unit;head=(head+1)%LIMIT;len=Math.min(len+1,LIMIT);
        pending=true;reported=false;dirty.run();
    }
    void credit(int balls){
        if(!pending||balls<0||balls>1500)throw new IllegalStateException("counter credit");
        if(days!=null)days.started.credit(balls);
        net+=balls;delta[(head+LIMIT-1)%LIMIT]+=balls;dirty.run();
    }
    void hit(boolean rush,int chain){
        if(!pending||reported)return;
        if(days!=null)days.started.hit(rush,chain);
        since=0;lowerBound=false;reported=true;wins++;if(!rush)initial++;
        current=chain;best=Math.max(best,current);dirty.run();
    }
    void phase(Machine m){
        if(m.phase==Machine.Phase.WIN)hit(m.run.rush(),m.chain);
        if(m.phase==Machine.Phase.RETURN&&!m.high()&&current!=0){current=0;dirty.run();}
        signal=m.paying()||m.phase==Machine.Phase.BONUS;
    }
    // Ledger.close also pays the uncredited remainder of a started ticket.
    void close(Machine m){
        if(pending&&m.ledger!=null&&m.ledger.remaining>0){
            if(!reported)hit(m.run.rush(),m.run.rush()?m.chain+1:1);
            credit(m.ledger.remaining);
        }
        if(days!=null)days.started=null;
        pending=reported=signal=false;current=0;dirty.run();
    }
    int change(int i){return delta[(head+LIMIT-len+i)%LIMIT];}
    long[] points(){
        long[] a=new long[len+1];a[len]=net;
        for(int i=len-1;i>=0;i--)a[i]=a[i+1]-change(i);
        return a;
    }
    static void put(int[] a,int i,long n){a[i]=(int)n;a[i+1]=(int)(n>>>32);}
    static long get(int[] a,int i){return Integer.toUnsignedLong(a[i])|((long)a[i+1]<<32);}
    int[] snapshot(){
        int[] a=new int[RelayState.SIZE];a[0]=FORMAT;a[1]=len;
        put(a,2,spins);put(a,4,normal);put(a,6,initial);put(a,8,wins);put(a,10,net);
        a[12]=current;a[13]=best;a[14]=signal?1:0;
        // Zero in slot 15 denotes a snapshot without a stored counter.
        a[15]=lowerBound?-since:since+1;
        for(int i=0;i<len;i++)a[FIRST+i]=change(i);
        return a;
    }
    static Hall decode(int[] a,boolean disk){return decode(a,disk,false);}
    static Hall decode(int[] a,boolean disk,boolean daily){
        if(a==null||(a.length!=RelayState.SIZE&&a.length!=92)||a[0]!=FORMAT||a[1]<0||a[1]>LIMIT)return null;
        Hall h=new Hall();
        h.spins=get(a,2);h.normal=get(a,4);h.initial=get(a,6);h.wins=get(a,8);h.net=get(a,10);
        h.current=disk?0:a[12];h.best=a[13];h.signal=!disk&&a[14]!=0;
        if(h.initial<0||h.normal<h.initial||h.spins<h.normal||h.wins<h.initial||h.wins>h.spins||
           h.current<0||h.current>h.best||(!daily&&h.best>h.wins)||Math.abs((double)h.net)>9e15||a[1]>h.spins)return null;
        h.len=a[1];h.head=h.len%LIMIT;
        for(int i=0;i<h.len;i++){
            int value=a[FIRST+i];if(value< -150||value>1450)return null;
            h.delta[i]=value;
        }
        if(a[15]!=0){
            long n=a[15]<0?-(long)a[15]:a[15]-1L;
            if(n>CAP||n>h.spins)return null;
            h.since=(int)n;h.lowerBound=a[15]<0;
        }else if(h.wins==0){
            h.since=(int)Math.min(CAP,h.spins);h.lowerBound=h.spins>CAP;
        }else{
            // Every completed jackpot has positive net balls at all supported rates.
            while(h.since<h.len&&h.change(h.len-1-h.since)<=0)h.since++;
            h.lowerBound=h.since==h.len && h.spins>h.len;
        }
        return h;
    }
    static String signed(long n){return (n>0?"+":"")+String.format(java.util.Locale.ROOT,"%,d",n);}
    static final class Edges{
        boolean powered;int lastChain;
        boolean power(boolean now){if(now==powered)return false;powered=now;return true;}
        boolean ten(int n){if(n==lastChain)return false;lastChain=n;return n==10;}
    }
}
