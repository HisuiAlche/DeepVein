package vein;
import java.util.SplittableRandom;

/** Conditional on a non-seven first win. Partition probability mass BEFORE
 * selecting the result. Never choose a target hole or sample a second path. */
record PromotionDraw(boolean challenge,boolean big,boolean upgrade,Kroon bowl){
    boolean rush(){return big||upgrade;}
    static final double Q=.13+.87*.52, L=(1-Q*.38)/(9*Q);
    static final double POOL=.13*Math.min(L,.62/9)+.87*(Math.min(.26*L,.48/9)+Math.min(.26*L,.52*.62/9));
    static PromotionDraw choose(boolean premium,SplittableRandom rng,int percent){
        double r=premium?1:.52;
        double normalLoss=(1-r)/9,bigLoss=r*.62/9;
        double normalWin=premium?0:r*L*.5,bigWin=r*L-normalWin;
        double share=percent*.01*(Q*L)/POOL;
        double small=Math.min(normalWin,normalLoss)*share,large=Math.min(bigWin,bigLoss)*share;
        double u=rng.nextDouble();
        if(u<2*(small+large)){
            boolean big=u>=2*small;
            Kroon path=new Kroon(rng.nextLong());
            return new PromotionDraw(true,big,path.won(),path);
        }
        u-=2*(small+large);
        if((u-=normalLoss-small)<0)return new PromotionDraw(true,false,false,null);
        if((u-=bigLoss-large)<0)return new PromotionDraw(true,true,false,null);
        if((u-=normalWin-small)<0)return new PromotionDraw(true,false,true,null);
        if((u-=bigWin-large)<0)return new PromotionDraw(true,true,true,null);
        if((u-=r*(.38-L))<0)return new PromotionDraw(false,true,true,null);
        return new PromotionDraw(false,u<(r*.62-bigLoss),false,null);
    }
}
