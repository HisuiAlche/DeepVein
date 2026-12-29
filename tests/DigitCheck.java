package vein;
class DigitCheck {
 public static void main(String[] args) {
    var m=new Machine(230);int[][] count=new int[10][3]; int st=0;
    for(int i=0;i<500000;i++){
        m.left=i>=450000?12:0;
        var t=m.draw(); if(!t.hit())continue;
        int n=t.digit(),r=Rules.rounds(t);
        if((n==7||m.high())&&(r!=10||!t.rushIn()))throw new AssertionError();
        if(m.high()){st++;continue;}
        m.run=t;m.plan();m.target=m.late?30:r*10;
        count[n][m.grade()]++;
    }
    for(int n=1;n<=9;n++){
        if(n!=7&&(count[n][0]==0||count[n][1]==0)||n==7&&(count[n][0]+count[n][1]>0))throw new AssertionError();
        System.out.printf("digit %d displayed tiers %d %d %d%n",n,count[n][0],count[n][1],count[n][2]);
    }
    System.out.println(st+" ST wins with 10R");
 }
}
