package vein;
record Fit(int x,int y,int w,int h){
    static Fit screen(int width,int height){
        double scale=Math.min(width/(double)Dashboard.WIDTH,height/(double)Dashboard.HEIGHT);
        int w=Math.max(1,(int)Math.round(Dashboard.WIDTH*scale)),h=Math.max(1,(int)Math.round(Dashboard.HEIGHT*scale));
        return new Fit((width-w)/2,(height-h)/2,w,h);
    }
    boolean inside(double a,double b){return a>=x&&a<x+w&&b>=y&&b<y+h;}
    int localX(double a){return (int)Math.floor((a-x)*Dashboard.WIDTH/w);}
    int localY(double b){return (int)Math.floor((b-y)*Dashboard.HEIGHT/h);}
}
