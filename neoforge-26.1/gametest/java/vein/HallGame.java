package vein;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.*;


public class HallGame {

    public static void tower(GameTestHelper t){
        var l=t.getLevel();var p=FakePlayerFactory.getMinecraft(l);
        var b=t.absolutePos(new BlockPos(2,1,2));
        var s=Tables.MACHINE.get().defaultBlockState().setValue(Tables.TALL,true);
        l.setBlockAndUpdate(b,s);s.getBlock().setPlacedBy(l,b,s,p,new ItemStack(Tables.CABINET.get()));
        var r=(Tables.Record)l.getBlockEntity(b);
        t.assertTrue(r!=null&&p.getUUID().equals(r.owner)&&Tables.linked(l,b),"tower owner");
        l.setBlockAndUpdate(b.above(2),Tables.COUNTER.get().defaultBlockState());
        var lamp=b.east();l.setBlockAndUpdate(lamp,Blocks.REDSTONE_LAMP.defaultBlockState());
        r.power(true);
        t.assertTrue(l.getBlockState(lamp).getValue(BlockStateProperties.LIT),"redstone lamp");
        t.assertTrue(l.getBestNeighborSignal(lamp.above())==15,"top output");
        var client=new Tables.Record(b,s);
        client.handleUpdateTag(GameSuite.read(t,r.getUpdateTag(l.registryAccess())));
        t.assertTrue(client.visibleGap==0&&client.visibleWins==0,"initial display");
        r.hall.dirty=r::saveHistory;r.hall.begin(false,75);r.sync();
        client.onDataPacket(null,GameSuite.read(t,r.getUpdateTag(l.registryAccess())));
        t.assertTrue(client.visibleGap==1&&client.visibleWins==0,"live spin update");
        r.hall.hit(false,1);r.hall.credit(450);r.sync();
        client.onDataPacket(null,GameSuite.read(t,r.getUpdateTag(l.registryAccess())));
        t.assertTrue(client.visibleGap==0&&client.visibleWins==1&&client.visibleChain==1,"live win update");
        t.assertTrue(client.hall.spins==0&&client.owner==null,"only public counter values");
        var copy=new Tables.Record(b,s);copy.loadWithComponents(GameSuite.read(t,r.saveWithoutMetadata(t.getLevel().registryAccess())));
        t.assertTrue(!copy.output&&copy.hall.net==375&&copy.hall.current==0&&copy.hall.best==1,"persist");
        r.power(false);
        t.runAfterDelay(8,()->{
            t.assertTrue(!l.getBlockState(lamp).getValue(BlockStateProperties.LIT),"lamp off");
            l.removeBlock(b,false);
            t.assertTrue(l.isEmptyBlock(b.above())&&l.isEmptyBlock(b.above(2)),"pickup both");
            t.succeed();
        });
    }

    public static void upgrade(GameTestHelper t){
        var l=t.getLevel();var p=FakePlayerFactory.getMinecraft(l);
        var b=t.absolutePos(new BlockPos(2,1,2));var s=Tables.MACHINE.get().defaultBlockState();
        l.setBlockAndUpdate(b,s);var r=(Tables.Record)l.getBlockEntity(b);
        r.owner=p.getUUID();r.setting=5;r.rate=2;
        p.setPos(b.getX()+.5,b.getY(),b.getZ()-2);p.setShiftKeyDown(true);
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;p.setItemInHand(hand,new ItemStack(Tables.KEY.get()));
        l.setBlockAndUpdate(b.above(),Blocks.GLASS.defaultBlockState());Tables.access(l,b,p,hand,false);
        t.assertTrue(l.getBlockState(b.above()).is(Blocks.GLASS)&&!Tables.linked(l,b),"ceiling preserved");
        l.removeBlock(b.above(),false);Tables.access(l,b,p,hand,false);
        t.assertTrue(Tables.linked(l,b)&&r.setting==5&&r.rate==2&&r==l.getBlockEntity(b),"upgrade");
        p.setShiftKeyDown(false);p.setItemInHand(hand,new ItemStack(Tables.METER.get()));
        var hit=new BlockHitResult(Vec3.atCenterOf(b.above()),Direction.NORTH,b.above(),false);
        Tables.METER.get().useOn(new UseOnContext(p,hand,hit));
        t.assertTrue(l.getBlockState(b.above(2)).is(Tables.COUNTER.get()),"front attach");
        p.setItemInHand(hand,new ItemStack(Tables.KEY.get()));p.setShiftKeyDown(true);Tables.access(l,b,p,hand,true);
        t.assertTrue(l.isEmptyBlock(b.above(2))&&Tables.linked(l,b),"detach");
        p.setShiftKeyDown(false);l.removeBlock(b,false);t.succeed();
    }

    public static void place(GameTestHelper t){
        var l=t.getLevel();var p=FakePlayerFactory.getMinecraft(l);var b=t.absolutePos(new BlockPos(2,1,2));
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;p.setPos(b.getX()+.5,b.getY(),b.getZ()-2);
        l.setBlockAndUpdate(b.below(),Blocks.STONE.defaultBlockState());l.setBlockAndUpdate(b.above(),Blocks.GLASS.defaultBlockState());
        p.setItemInHand(hand,new ItemStack(Tables.CABINET.get()));
        var ctx=new UseOnContext(p,hand,new BlockHitResult(Vec3.atCenterOf(b.below()),Direction.UP,b.below(),false));
        Tables.CABINET.get().useOn(ctx);
        t.assertTrue(l.isEmptyBlock(b)&&l.getBlockState(b.above()).is(Blocks.GLASS)&&p.getMainHandItem().getCount()==1,"blocked");
        l.removeBlock(b.above(),false);Tables.CABINET.get().useOn(ctx);
        t.assertTrue(Tables.linked(l,b),"actual placement");
        t.assertTrue(l.getBlockState(b.above()).getValue(BlockStateProperties.HORIZONTAL_FACING)==p.getDirection().getOpposite(),"facing");
        l.removeBlock(b,false);t.succeed();
    }

    public static void packet(GameTestHelper t){
        var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try{
            for(int i=0;i<10000;i++){
                var msg=new Relay.Room(437L*i,i%5|((i%4)<<3),123456*i);
                msg.encode(buf);t.assertTrue(buf.readableBytes()==13&&msg.equals(Relay.Room.decode(buf)),"13 byte room");buf.clear();
            }
        }finally{buf.release();}
        t.succeed();
    }

    public static void days(GameTestHelper t){
        var l=t.getLevel();var b=t.absolutePos(new BlockPos(2,1,2));
        var s=Tables.MACHINE.get().defaultBlockState();
        l.setBlockAndUpdate(b,s);
        var r=(Tables.Record)l.getBlockEntity(b);
        var old=new Hall();old.begin(false,75);old.hit(false,1);old.credit(450);
        var n=r.saveWithoutMetadata(t.getLevel().registryAccess());n.remove("BusinessDay");n.putIntArray("History",old.snapshot());
        r.loadWithComponents(GameSuite.read(t,n));t.assertTrue(r.hall.net==375&&r.todayWins()==0,"legacy");
        r.hall.begin(false,75);r.hall.hit(false,1);r.hall.credit(450);r.sync();
        t.assertTrue(r.visibleWins==1,"new display");
        r.days.date--;r.roll();
        t.assertTrue(r.visibleWins==0&&r.days.window[1].net==375,"roll");
        r.hall.begin(true,75);r.hall.hit(true,2);r.hall.credit(1500);r.sync();
        var restored=new Tables.Record(b,s);restored.loadWithComponents(GameSuite.read(t,r.saveWithoutMetadata(t.getLevel().registryAccess())));
        t.assertTrue(restored.days.window[0].best==2&&restored.days.window[1].wins==1&&restored.hall.net==2175,"reload");
        var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try{
            var msg=new Relay.ReportData(r.days.pages(r.hall,"09:00 日本時間"));
            msg.encode(buf);var pages=Relay.ReportData.decode(buf).pages();
            t.assertTrue(buf.readableBytes()==0&&pages.rows()[3].net==2175&&pages.rows()[0].best==2
                &&pages.rows()[1].net==375&&pages.rows()[2].spins==0,"four day packet");
        }finally{buf.release();}
        r.days.reset();r.sync();
        t.assertTrue(r.visibleWins==0&&r.hall.net==2175&&r.days.window[1].wins==1,"reset");
        l.removeBlock(b,false);t.succeed();
    }

    public static void gap(GameTestHelper t){
        var l=t.getLevel();var b=t.absolutePos(new BlockPos(2,1,2));
        var s=Tables.MACHINE.get().defaultBlockState();
        l.setBlockAndUpdate(b,s);
        var r=(Tables.Record)l.getBlockEntity(b);
        r.hall.begin(false,75);r.hall.hit(false,1);r.hall.credit(450);
        for(int i=0;i<114;i++)r.hall.begin(i<12,75);
        r.sync();
        t.assertTrue(r.visibleGap==114&&r.todayWins()==1,"world counter");
        var replica=new Tables.Record(b,s);
        replica.handleUpdateTag(GameSuite.read(t,r.getUpdateTag(t.getLevel().registryAccess())));
        t.assertTrue(replica.visibleGap==114&&replica.visibleWins==1,"client");
        replica.loadWithComponents(GameSuite.read(t,r.saveWithoutMetadata(t.getLevel().registryAccess())));
        t.assertTrue(replica.hall.todayGap()==114,"restart");
        var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try{
            new Relay.ReportData(r.days.pages(r.hall,"09:00")).encode(buf);
            t.assertTrue(Relay.ReportData.decode(buf).pages().rows()[0].gap()==114,"report");
        }finally{buf.release();}
        r.hall.begin(false,75);r.hall.hit(false,1);r.sync();
        t.assertTrue(r.visibleGap==0&&r.todayWins()==2&&r.hall.spins==116,"separate totals");
        l.removeBlock(b,false);t.succeed();
    }
}
