package vein;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("deepvein")
@PrefixGameTestTemplate(false)
public class SeatingGame {
    @GameTest(template="empty")
    public static void seating(GameTestHelper t){
        var l=t.getLevel();var a=PrizeGame.player(t,"SeatA");var b=PrizeGame.player(t,"SeatB");
        var pos=t.absolutePos(new BlockPos(2,1,2));
        var state=Tables.MACHINE.get().defaultBlockState().setValue(Tables.TALL,true);
        var prev=House.wallet;
        try{
            House.wallet=new Wallet(Chips.single("minecraft:emerald"));
            l.setBlockAndUpdate(pos,state);state.getBlock().setPlacedBy(l,pos,state,a,new ItemStack(Tables.CABINET.get()));
            var r=(Tables.Record)l.getBlockEntity(pos);
            a.setPos(pos.getX()+.5,pos.getY(),pos.getZ()-2);b.setPos(a.position());
            a.getInventory().items.set(0,new ItemStack(Items.EMERALD,12));
            r.hall.begin(false,75);var before=r.saveWithoutMetadata(t.getLevel().registryAccess());
            t.assertTrue(!before.contains("LastSeated")&&a.getUUID().equals(r.owner),"legacy and independent owner");
            var first=House.sit(a,r);
            t.assertTrue(first.notice&&first.m.currentGap()==1,"first");
            House.input(a,new Relay.Input(first.id,Wire.NOTICE_OK));
            t.assertTrue(first.notice,"before ready");
            first.command(Relay.PING);
            int power=first.m.board.power;
            for(int k:new int[]{32,10,Wire.PUSH_ONLY,Wire.ASK,'A',Wire.POWER+91})House.input(a,new Relay.Input(first.id,k));
            House.input(b,new Relay.Input(first.id,Wire.NOTICE_OK));
            House.input(a,new Relay.Input(first.id+1,Wire.NOTICE_OK));
            first.tick();
            t.assertTrue(first.notice&&first.age==0&&r.lastSeated==null&&!first.m.auto&&!first.m.checking&&first.m.board.power==power
                &&first.m.ledger.invested==0&&first.m.board.shots==0&&a.getInventory().items.get(0).getCount()==12,"blocked until OK");
            House.leave(a);
            t.assertTrue(!House.busy(r)&&r.lastSeated==null,"cancel");
            var second=House.sit(a,r);
            second.command(Relay.PING);
            House.input(a,new Relay.Input(first.id,Wire.NOTICE_OK));
            t.assertTrue(second.notice,"stale");
            House.input(a,new Relay.Input(second.id,Wire.NOTICE_OK));
            t.assertTrue(!second.notice&&a.getUUID().equals(r.lastSeated)&&!second.m.auto,"ack");
            House.input(a,new Relay.Input(second.id,Wire.POWER+87));
            t.assertTrue(second.m.board.power==87,"enabled");
            House.leave(a);
            var saved=r.saveWithoutMetadata(t.getLevel().registryAccess());
            t.assertTrue(saved.hasUUID("LastSeated")&&!r.getUpdateTag(t.getLevel().registryAccess()).contains("LastSeated"),"save and privacy");
            r.loadWithComponents(before,t.getLevel().registryAccess());t.assertTrue(r.lastSeated==null,"upgrade");
            r.loadWithComponents(saved,t.getLevel().registryAccess());t.assertTrue(!House.sit(a,r).notice,"same player after load");House.leave(a);
            var other=House.sit(b,r);t.assertTrue(other.notice,"different player");
            other.command(Relay.PING);other.idle=1200;other.tick();
            t.assertTrue(!House.busy(r)&&a.getUUID().equals(r.lastSeated),"timeout preserves last confirmed");
            other=House.sit(b,r);other.command(Relay.PING);other.command(Wire.NOTICE_OK);House.leave(b);
            t.assertTrue(b.getUUID().equals(r.lastSeated)&&a.getUUID().equals(r.owner),"changed without reassigning ownership");
            t.assertTrue(!House.sit(b,r).notice,"B twice");House.leave(b);
            t.assertTrue(House.sit(a,r).notice,"A after B");House.leave(a);
            var fresh=new Tables.Record(pos,state);
            t.assertTrue(fresh.lastSeated==null,"separate machine");
        }finally{House.leave(a);House.leave(b);House.wallet=prev;}
        t.succeed();
    }
}
