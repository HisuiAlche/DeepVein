package vein;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.network.PacketDistributor;
import static vein.Prizes.*;

/** Only accessed on the authoritative server thread. One offer per ticket. */
final class Exchange {
    static List<Offer> offers=List.of();
    static boolean enabled;
    static long serial;
    record Ticket(ServerPlayer player,ServerLevel level,BlockPos pos,long nonce,int best){}
    static final Map<UUID,Ticket> open=new HashMap<>();
    static Item resolve(String key){
        var id=ResourceLocation.tryParse(key);
        return id==null?Items.AIR:BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR);
    }
    static void load(Path file){
        open.clear();enabled=false;offers=List.of();
        if(House.wallet==null||!Chips.flags.exchange())return;
        try{
            var list=Prizes.read(file,House.wallet.c.ids);
            for(Offer o:list){
                Item i=resolve(o.id());
                if(i==Items.AIR||House.wallet.types.containsKey(i)||o.count()>new ItemStack(i).getMaxStackSize())
                    throw new IllegalArgumentException("Invalid item, currency or stack "+o.id());
            }
            offers=list;enabled=true;
        }catch(Exception ex){System.err.println("[Deep Vein] Invalid [exchange]offer, paid exchange disabled: "+ex);}
    }
    // Persist inventory and receipt in the same player save, including respawn.
    static final String TAG="deepvein_claimed_v1";
    static int mask(Player p){return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(TAG)&7;}
    static void claim(Player p,int i){
        var root=p.getPersistentData();var data=root.getCompound(Player.PERSISTED_NBT_TAG);
        data.putInt(TAG,mask(p)|(1<<i));root.put(Player.PERSISTED_NBT_TAG,data);
    }
    static State state(Player p,int best){
        Wallet w=House.wallet;boolean multi=w!=null&&w.c.multi;
        long balance=w==null?0:w.usable(p,1);
        return new State(best,mask(p),balance,House.currency,offers,enabled,multi,Chips.flags.rewards());
    }
    static int transfer(Player p,int best,int index){
        State s=state(p,best);
        int valid=s.check(index);if(valid!=OK)return valid;
        Offer o=s.item(index);Item gift=resolve(o.id());
        Wallet w=House.wallet;
        if(gift==Items.AIR||w!=null&&w.types.containsKey(gift))return INVALID;
        if(index<3){
            var out=p.getInventory().items.toArray(ItemStack[]::new);
            if(Wallet.add(out,gift,1)!=0)return FULL;
            Wallet.commit(p,out);claim(p,index);
        }else{
            if(!Chips.flags.exchange()||w==null)return DISABLED;
            if(!w.purchase(p,o.price(),false,gift,o.count()))return FULL;
            Wallet.receipt(p,w.c.name+" ｜ 景品交換 "+o.id()+" ×"+o.count()+"  支払 "+s.cost(o.price()));
        }
        return OK;
    }
    static boolean near(ServerPlayer p,ServerLevel level,BlockPos b){
        return p.serverLevel()==level&&!p.hasDisconnected()&&p.isAlive()&&!p.isSpectator()&&
            p.containerMenu==p.inventoryMenu&&!House.seated(p)&&p.distanceToSqr(b.getX()+.5,b.getY()+.5,b.getZ()+.5)<=36
            &&level.hasChunkAt(b)&&level.getBlockState(b).is(Decor.SHOP.get());
    }
    static void show(ServerPlayer p,BlockPos b,int best,int index,int status){
        Ticket t=new Ticket(p,p.serverLevel(),b.immutable(),++serial,best);
        open.put(p.getUUID(),t);
        Relay.bus.send(PacketDistributor.PLAYER.with(()->p),new Relay.Catalog(t.nonce,index,status,state(p,best)));
    }
    static void enter(ServerPlayer p,BlockPos b){
        if(!near(p,p.serverLevel(),b))return;
        var file=p.serverLevel().getServer().getWorldPath(LevelResource.ROOT).resolve("data/deepvein/players/"+p.getUUID()+".txt");
        show(p,b,Journal.read(file)[1],-1,0);
    }
    static int redeem(ServerPlayer p,long nonce,int i){
        Ticket t=open.get(p.getUUID());
        if(t==null||t.nonce!=nonce||t.player!=p)return INVALID;
        open.remove(p.getUUID());
        if(!near(p,t.level,t.pos))return INVALID;
        return transfer(p,t.best,i);
    }
    static void input(ServerPlayer p,Relay.Order msg){
        Ticket t=open.get(p.getUUID());
        if(t==null||t.player!=p||t.nonce!=msg.nonce())return;
        if(msg.index()==-1){open.remove(p.getUUID());return;}
        int result=redeem(p,t.nonce,msg.index());
        if(p.hasDisconnected())return;
        if(result==INVALID){
            Relay.bus.send(PacketDistributor.PLAYER.with(()->p),new Relay.Catalog(0,-1,INVALID,state(p,0)));return;
        }
        if(result==OK)p.inventoryMenu.broadcastChanges();
        show(p,t.pos,t.best,msg.index(),result);
    }
}
