package vein;
import static vein.Machine.Phase.*;
import java.io.*;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
public class Controls {
    static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
    static void click(Dashboard d,Machine m,int x,int y){d.down(m,x,y);d.up(m,x,y);}
    static void seatedControls(){
        var m=new Machine(1);m.mount();
        var sent=new ArrayList<Integer>();
        m.remote=sent::add;
        var d=new Dashboard();
        for(char key:"JDGSIPYHK".toCharArray()){
            d.key(m,key);
            ok(!m.freePlay&&m.menu==0&&m.view==null&&d.meter==null&&d.shop==null,"practice shortcut "+key);
        }
        click(d,m,1380,65);click(d,m,1575,112);
        ok(d.meter==null&&d.shop==null&&sent.isEmpty(),"practice controls on a server seat");
        d.key(m,'C');ok(m.custom.open,"seat custom settings");d.key(m,27);
        d.key(m,'L');ok(m.audio.open,"seat audio settings");d.key(m,27);
        d.key(m,32);ok(sent.equals(List.of(32)),"seat forwards fire to server");
    }
    static void mouse() throws Exception{
        Dashboard d=new Dashboard(); Machine m=new Machine(931);m.mount();m.practice(100);
        click(d,m,1060,1010);ok(m.auto&&m.board.shots==1,"toggle start");
        m.update(700);ok(m.board.shots==2,"stays on");click(d,m,1060,1010);
        m.update(750);ok(!m.auto&&m.board.shots==2,"stays off");
        d.down(m,1430,850);d.move(m,1710,850);ok(m.board.power==100,"slider max");
        d.up(m,1100,850);ok(m.board.power==5&&!m.auto,"slider min");
        d.down(m,1104,858);d.up(m,1204,758);ok(m.board.power==79&&!m.auto,"handle drag");
        click(d,m,1104,858);ok(m.auto,"handle click");
        d.key(m,32);ok(!m.auto,"space");
        for(boolean zoom:new boolean[]{false,true}){
            m.open(1);m.command('T');
            while(m.view.phase!=PUSH)m.view.tick(m.view.span-m.view.age);
            d.cabinet.zoom=zoom;
            click(d,m,640,zoom?505:401);
            ok(m.view.phase==STRIKE&&!m.auto,"demo PUSH zoom="+zoom);
            m.command(27);
        }
        var sent=new ArrayList<Integer>();
        m.remote=sent::add;m.phase=PUSH;
        for(boolean z:new boolean[]{true,false}){
            d.cabinet.zoom=z;click(d,m,640,z?512:405);click(d,m,1055,z?836:1010);
        }
        click(d,m,1104,860);
        ok(sent.size()==5&&sent.stream().allMatch(i->i==Wire.PUSH_ONLY),"PUSH must never toggle "+sent);
        m.phase=IDLE;d.down(m,1400,857);d.up(m,1600,857);
        ok(sent.get(sent.size()-1)==Wire.POWER+m.board.power,"power message");
        click(d,m,1450,980);ok(sent.get(sent.size()-1)==Wire.ASK,"ask");
        for(int[] size:new int[][]{{1280,720},{1920,1080},{2560,1440},{3840,2160},{427,240},{480,270}}){
            Fit f=Fit.screen(size[0],size[1]);
            ok(f.h()==size[1]&&f.y()==0,"16:9 height");
            ok(Math.abs(f.localX(f.x()+f.w()*0.875)-1470)<=1,"pointer x");
            ok(Math.abs(f.localY(f.y()+f.h()*.75)-810)<=1,"pointer y");
        }
        System.out.println("Mouse toggle, drag, clamp, release, normal + zoom PUSH, 6 aspect/GUI mappings OK");
    }
    static void accounting() throws Exception{
        Dashboard d=new Dashboard(); d.token="deepvein:token";
        for(int bet:Rules.BETS){
            Economy.Account wallet=new Economy.Account(10*bet);
            Machine m=wallet.machine(bet,3);m.mount();m.balance=wallet.credit;
            var cues=new ArrayList<Integer>();m.fx=cues::add;
            var win=new Machine.Ticket(true,false,6,0,3,0,3,false,false,false,false,-1,0);
            ok(m.ledger.reserve(),"debit");m.stock.add(win);m.start();m.queue();m.refresh();
            ok(m.refund==bet&&m.unknown()&&m.difference()==-75,"no spoiler");
            while(m.phase!=PUSH)Verify.step(m);
            d.down(m,640,409);ok(m.phase==STRIKE&&cues.contains(47)&&cues.contains(48),"two cues");
            Verify.step(m);m.refresh();ok(m.refund==7*bet&&m.uncertain(),"unpaid");
            while(!m.collecting())Verify.step(m); m.award();m.refresh();ok(m.refund==7*bet,"partial");
            Verify.step(m);m.refresh();
            ok(m.heldBalls==450&&m.invested==2*bet&&m.difference()==375,"bank");
            m.queue();m.refresh();ok(m.heldBalls==375&&wallet.credit==8*bet&&m.pending==2*bet,"use balls first");
            m.balance=wallet.credit;
            m.ask(true);int age=m.age;
            m.update(500);ok(m.checking&&age==m.age&&m.refund==7*bet,"freeze");
            m.ask(false);ok(!m.checking&&!m.auto,"resume");
            Machine mirror=new Machine(3);mirror.mount();mirror.remote=i->{};
            var state=RelayState.capture(m,true,new int[]{48,49});
            ok(RelayState.valid(state),"cue range");
            RelayState.apply(state,mirror);
            ok(mirror.heldBalls==375&&mirror.pending==2*bet&&mirror.refund==7*bet,"server snapshot");
            if(bet==2){
                new File("qa").mkdirs();
                ImageIO.write(d.render(mirror),"png",new File("qa/panel9.png"));
                mirror.checking=true;
                ImageIO.write(d.render(mirror),"png",new File("qa/receipt9.png"));
            }
            m.ledger.close();m.ledger.close();ok(wallet.credit==15*bet,"close exactly once");
        }
        System.out.println("Bank, pending bets, close estimate, pending award, freeze, snapshot and re-use at all stakes OK");
    }
    static void sound() throws Exception{
        try(var out=new BufferedOutputStream(new FileOutputStream("qa/drop9.pcm"))){
            for(int id:new int[]{47,48}){
                var mix=new Sfx.Mix();byte[] data=new byte[960];
                for(int k=0;k<175;k++){
                    if(k==0){mix.event(43);mix.event(id);}
                    if(k==(id==47?39:29))mix.event(44);
                    if(id==48&&k==91)mix.event(6);
                    mix.fill(data,-1,0,.84f);out.write(data);
                }
            }
        }
    }
    public static void main(String[] args)throws Exception{seatedControls();mouse();accounting();sound();}
}
