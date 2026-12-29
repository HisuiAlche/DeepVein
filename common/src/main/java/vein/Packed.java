package vein;

import java.util.Arrays;

/** Self contained: no previous frame or dictionary, bounded 100 x 5 bytes. */
final class Packed{
    static final int HEADER=(RelayState.SIZE+7)/8,MAX=HEADER+RelayState.SIZE*5;
    static byte[] encode(int[] a){
        if(a.length!=RelayState.SIZE)throw new IllegalArgumentException("state length");
        byte[] out=new byte[MAX];int n=HEADER;
        for(int i=0;i<a.length;i++){
            int v=a[i];
            if(v==0)continue;
            out[i>>3]|=1<<(i&7);
            int u=(v<<1)^(v>>31);
            while((u&~127)!=0){out[n++]=(byte)(128|(u&127));u>>>=7;}
            out[n++]=(byte)u;
        }
        return Arrays.copyOf(out,n);
    }
    static int[] decode(byte[] b){
        if(b.length<HEADER||b.length>MAX||(b[HEADER-1]&0xf0)!=0)throw new IllegalArgumentException("state size");
        int[] a=new int[RelayState.SIZE];int n=HEADER;
        for(int i=0;i<a.length;i++){
            if((b[i>>3]&(1<<(i&7)))==0)continue;
            int v=0,k=0;
            while(true){
                if(n>=b.length)throw new IllegalArgumentException("short state");
                int x=b[n++]&255;
                if(k==28&&x>15)throw new IllegalArgumentException("state overflow");
                v|=(x&127)<<k;
                if(x<128)break;
                k+=7;
            }
            a[i]=(v>>>1)^-(v&1);
        }
        if(n!=b.length)throw new IllegalArgumentException("trailing state");
        return a;
    }
}
