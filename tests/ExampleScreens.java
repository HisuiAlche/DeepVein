package vein;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.List;
/** Renders example client states, without using external mods or actual player data. */
class ExampleScreens {
    public static void main(String[] args)throws Exception{
        var out=Files.createDirectories(Path.of("guide"));
        var m=new Machine(88);m.mount();m.multi=false;m.stake=1;m.remote=k->{};
        m.total=m.balance=4096;m.heldBalls=m.balls=1500;m.spins=m.wins=m.chain=1;m.digits=new int[]{7,7,7};m.left=12;m.stage=6;m.last="星脈RUSH";m.invested=1;m.refund=20;
        Dashboard d=new Dashboard();d.token="鉱脈トークン";
        ImageIO.write(d.render(m),"png",out.resolve("table.png").toFile());
        m.checking=true;ImageIO.write(d.render(m),"png",out.resolve("payout.png").toFile());
        m.checking=false;m=new Machine(21);m.mount();m.multi=false;m.stake=1;m.total=m.balance=64;m.remote=k->{};d.notice=()->{};ImageIO.write(d.render(m),"png",out.resolve("notice.png").toFile());
        var view=new PrizeView(new Prizes.State(7,1,4096,"鉱脈トークン",List.of(),false,false,true),false,()->{});
        ImageIO.write(view.render(),"png",out.resolve("rewards.png").toFile());
    }
}
