package vein;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.nbt.CompoundTag;
import com.mojang.authlib.GameProfile;
import java.util.*;
import static vein.Prizes.*;

@GameTestHolder("deepvein")
@PrefixGameTestTemplate(false)
public class PrizeGame {
    static net.minecraft.server.level.ServerPlayer player(GameTestHelper t,String name){
        return FakePlayerFactory.get(t.getLevel(),new GameProfile(UUID.randomUUID(),name));
    }
    @GameTest(template="empty")
    public static void orders(GameTestHelper t){
        var l=t.getLevel();var p=player(t,"Buyer");var q=player(t,"Buyer2");
        var b=t.absolutePos(new BlockPos(2,1,2));l.setBlockAndUpdate(b,Decor.SHOP.get().defaultBlockState());
        var old=House.wallet;var list=Exchange.offers;boolean on=Exchange.enabled;var flags=Chips.flags;
        try{
            Chips.flags=Chips.DEFAULT_FEATURES;House.wallet=new Wallet(Chips.single("minecraft:emerald"));Exchange.enabled=true;
            Exchange.offers=List.of(new Offer("minecraft:gold_ingot",5,2));
            var v=p.getInventory().items;
            p.setPos(b.getX()+.5,b.getY(),b.getZ()-2);
            for(int i=0;i<v.size();i++)v.set(i,new ItemStack(Items.STONE,64));
            v.set(0,new ItemStack(Items.EMERALD,6));
            t.assertTrue(Exchange.transfer(p,0,3)==FULL&&v.get(0).getCount()==6,"full no debit");
            v.set(1,new ItemStack(Items.GOLD_INGOT,63));
            t.assertTrue(Exchange.transfer(p,0,3)==FULL&&v.get(1).getCount()==63,"partial rollback");
            v.set(0,new ItemStack(Items.EMERALD,5));
            Exchange.open.put(p.getUUID(),new Exchange.Ticket(p,l,b,10,0));
            t.assertTrue(Exchange.redeem(p,10,3)==OK&&v.get(0).is(Items.GOLD_INGOT)&&v.get(0).getCount()==1
                &&v.get(1).getCount()==64,"use freed slot");
            v.set(0,new ItemStack(Items.EMERALD,10));v.set(2,ItemStack.EMPTY);
            t.assertTrue(Exchange.redeem(p,10,3)==INVALID&&v.get(0).getCount()==10,"old nonce");
            Exchange.open.put(p.getUUID(),new Exchange.Ticket(p,l,b,11,0));
            t.assertTrue(Exchange.redeem(q,11,3)==INVALID&&Exchange.redeem(p,11,3)==OK,"session");
            t.assertTrue(Exchange.redeem(p,11,3)==INVALID&&v.get(0).getCount()==5,"double click");
            v.get(0).set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("variant"));
            t.assertTrue(Exchange.transfer(p,0,3)==SHORT&&v.get(0).getCount()==5,"tagged funds");
            v.set(0,new ItemStack(Items.EMERALD,4));
            t.assertTrue(Exchange.transfer(p,0,3)==SHORT&&v.get(0).getCount()==4,"insufficient");
            v.set(0,new ItemStack(Items.EMERALD,8));
            Exchange.open.put(p.getUUID(),new Exchange.Ticket(p,l,b,12,0));
            House.leave(p);t.assertTrue(Exchange.redeem(p,12,3)==INVALID,"logout");
            Exchange.open.put(p.getUUID(),new Exchange.Ticket(p,l,b,13,0));
            l.removeBlock(b,false);t.assertTrue(Exchange.redeem(p,13,3)==INVALID&&v.get(0).getCount()==8,"removed shop");
            t.assertTrue(Exchange.transfer(p,0,99)==INVALID,"invalid index");
        }finally{Chips.flags=flags;House.wallet=old;Exchange.offers=list;Exchange.enabled=on;Exchange.open.remove(p.getUUID());}
        t.succeed();
    }
    @GameTest(template="empty")
    public static void firstClaim(GameTestHelper t){
        var p=player(t,"Trophy");
        var slots=p.getInventory().items;
        for(int i=0;i<36;i++)slots.set(i,new ItemStack(Items.STONE,64));
        t.assertTrue(Exchange.transfer(p,10,2)==FULL&&Exchange.mask(p)==0,"retry");
        for(int i=0;i<3;i++){
            slots.set(i,ItemStack.EMPTY);
            t.assertTrue(Exchange.transfer(p,GOAL[i]-1,i)==LOCKED,"locked");
            t.assertTrue(Exchange.transfer(p,GOAL[i],i)==OK&&slots.get(i).is(Exchange.resolve(ID[i])),"milestone");
            t.assertTrue(Exchange.transfer(p,10,i)==TAKEN,"double claim");
        }
        CompoundTag n=p.saveWithoutId(new CompoundTag());
        var restored=player(t,"Restored");restored.load(n);
        t.assertTrue(Exchange.mask(restored)==7&&Exchange.transfer(restored,10,2)==TAKEN,"player save");
        t.succeed();
    }
    @GameTest(template="empty")
    public static void prizes(GameTestHelper t){
        var l=t.getLevel();var b=t.absolutePos(new BlockPos(2,1,2));
        for(int i=0;i<3;i++){
            var item=Exchange.resolve(ID[i]);var block=((BlockItem)item).getBlock();
            var state=block.defaultBlockState();
            if(i==0){
                t.assertTrue(!state.canSurvive(l,b),"requires wall");
                l.setBlockAndUpdate(b.south(),Blocks.STONE.defaultBlockState());
            }
            t.assertTrue(state.canSurvive(l,b),"placeable");l.setBlockAndUpdate(b,state);
            var drops=Block.getDrops(state,l,b,null);
            t.assertTrue(drops.size()==1&&drops.get(0).is(item)&&drops.get(0).getCount()==1,"drop "+i);
            l.removeBlock(b,false);
        }
        var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try{
            var pack=new Relay.Catalog(111,-1,0,new State(10,1,12,"minecraft:emerald",
                Collections.nCopies(36,new Offer("minecraft:gold_ingot",12,16)),true));
            pack.encode(buf);t.assertTrue(pack.equals(Relay.Catalog.decode(buf))&&buf.readableBytes()==0,"catalog");
            var order=new Relay.Order(111,38);order.encode(buf);t.assertTrue(order.equals(Relay.Order.decode(buf)),"order");
        }finally{buf.release();}
        t.succeed();
    }
}
