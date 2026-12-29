package vein;
import java.util.*;
import static vein.Verify.check;

class WatchBench{
    static volatile long sink;
    static final int TABLES=32,N=6000;
    static void measure(int mode,int viewers){
        var seats=new ArrayList<Watch<Integer>>();
        for(int i=0;i<TABLES;i++)seats.add(new Watch<>());
        var cues=new int[6];long sends=0,scans=0,checkSum=0;
        var elapsed=new long[N];var receivers=new byte[64][Watch.BYTES];
        double[] dist=new double[64];for(int j=0;j<64;j++)dist[j]=j<viewers?j+.5:30+j;
        for(int tick=0;tick<N;tick++){
            long start=System.nanoTime();
            for(int i=0;i<TABLES;i++){
                var w=seats.get(i);
                cues[0]=mode==2&&(tick+i)%9==0||mode==3?42:0;
                cues[1]=96;
                if(!w.due(mode==0?0:Watch.PLAY,cues,tick))continue;
                if(w.scan(tick)){
                    scans++;
                    for(int j=0;j<64;j++)if(dist[j]*dist[j]<576)w.viewers.add(j);
                }
                byte[] msg=null;
                for(int j:w.viewers){
                    if(dist[j]*dist[j]>=576)continue;
                    if(msg==null)msg=java.nio.ByteBuffer.allocate(13).putLong(i).put((byte)w.last).putInt(w.effects).array();
                    System.arraycopy(msg,0,receivers[j],0,13);
                    checkSum+=receivers[j][tick%13];sends++;
                }
                w.clear();
            }
            elapsed[tick]=System.nanoTime()-start;
        }
        sink=checkSum;Arrays.sort(elapsed);
        check(scans<=TABLES*N/10&&(mode!=0||scans+sends==0),"scans");
        check(sends<=TABLES*viewers*N/4,"upper limit");
        System.out.printf(Locale.ROOT,"%s viewers=%d packets/s/seat=%.2f bytes/s/seat=%.2f KiB/s/32=%.2f p95_ms=%.5f%n",
            new String[]{"idle","steady","play","stress"}[mode],viewers,sends*20./N/TABLES,sends*260./N/TABLES,sends*260./N/1024,elapsed[N*95/100]*1e-6);
    }
    public static void main(String[] args){
        var w=new Watch<Integer>();int[] cues={100,97,0,0,0,0};
        check(w.due(1,cues,0)&&w.effects==0,"voice filter");w.clear();
        cues[0]=41;check(!w.due(1,cues,1),"throttle");cues[0]=0;
        check(w.due(1,cues,4)&&w.effects==41,"batch");w.clear();
        check(!w.due(1,cues,9)&&w.due(2,cues,10),"no repeated frame");
        check(w.due(0,cues,11)&&!w.due(0,cues,12),"stop once");
        for(int i=0;i<4;i++)for(int n:new int[]{0,1,8,24})measure(i,n);
    }
}
