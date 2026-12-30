package vein;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

/** Minecraft inventory adapter. Only runs on the server thread. */
final class Wallet {
    final Chips c;
    final Item[] coins;
    final IdentityHashMap<Item,Integer> types=new IdentityHashMap<>();
    Wallet(Chips c){
        this.c=c;coins=new Item[c.ids.length];
        for(int i=0;i<coins.length;i++){
            String id=c.ids[i];Item item=Exchange.resolve(id);
            if(item==Items.AIR||item==Tables.KEY.get()||item==Tables.CABINET.get()
                ||Arrays.asList(Prizes.ID).contains(id)||new ItemStack(item).getMaxStackSize()<2||types.put(item,i)!=null)
                throw new IllegalArgumentException((c.multi?"[currency]"+c.value[i]:"[economy]token")+" invalid, duplicate, unstackable or reserved / 未登録・重複・スタック不可・予約済み: "+id);
            coins[i]=item;
        }
    }
    int type(ItemStack s){
        if(s.isEmpty()||!s.getComponentsPatch().isEmpty())return -1;
        return types.getOrDefault(s.getItem(),-1);
    }
    long total(Player p,int denomination){
        long total=0;
        for(ItemStack s:p.getInventory().getNonEquipmentItems()){
            int i=type(s);
            if(i>=0&&(denomination==0||c.value[i]==denomination))total=Math.addExact(total,(long)c.value[i]*s.getCount());
        }
        return total;
    }
    long usable(Player p,int bet){return total(p,c.multi&&!c.auto?bet:0);}
    static void commit(Player p,ItemStack[] after){
        var slots=p.getInventory().getNonEquipmentItems();
        for(int j=0;j<after.length;j++)if(after[j]!=slots.get(j))slots.set(j,after[j].isEmpty()?ItemStack.EMPTY:after[j]);
        p.getInventory().setChanged();
    }
    // Return the unplaced count. Fill existing stacks before occupying a free slot.
    static long add(ItemStack[] out,Item item,long count){
        if(count==0)return 0;
        ItemStack model=new ItemStack(item);
        int max=Math.min(64,model.getMaxStackSize());
        for(int pass=0;pass<2&&count>0;pass++)for(int j=0;j<out.length&&count>0;j++){
            var s=out[j];
            if(pass==0?(s.isEmpty()||!ItemStack.isSameItemSameComponents(s,model)):!s.isEmpty())continue;
            int n=(int)Math.min(count,max-s.getCount());
            if(n>0){out[j]=s.isEmpty()?new ItemStack(item,n):s.copy();if(!s.isEmpty())out[j].grow(n);count-=n;}
        }
        return count;
    }
    boolean purchase(Player p,int cost,boolean table,Item reward,int quantity){
        var src=p.getInventory().getNonEquipmentItems();
        long[] stock=new long[coins.length];
        for(ItemStack s:src){int k=type(s);if(k>=0)stock[k]+=s.getCount();}
        return c.spend(stock,cost,table,delta->{
            ItemStack[] out=src.toArray(ItemStack[]::new);
            for(int i=0;i<coins.length;i++){
                long left=-delta[i];
                while(left>0){
                    int smallest=-1;
                    for(int j=0;j<out.length;j++)if(type(out[j])==i&&(smallest<0||out[j].getCount()<out[smallest].getCount()))smallest=j;
                    if(smallest<0)return false;
                    int n=(int)Math.min(left,out[smallest].getCount());
                    ItemStack reduced=out[smallest].copy();reduced.shrink(n);out[smallest]=reduced;left-=n;
                }
            }
            for(int i=0;i<coins.length;i++)if(delta[i]>0&&add(out,coins[i],delta[i])!=0)return false;
            if(quantity>0&&add(out,reward,quantity)!=0)return false;
            commit(p,out);return true;
        });
    }
    // Per-currency pending amounts and an active-session checkpoint are part of the
    // same player NBT snapshot as inventory. No external balance file or async writes.
    static CompoundTag data(Player p){
        var root=p.getPersistentData();String field=Player.PERSISTED_NBT_TAG;
        if(!root.contains(field))root.put(field,new CompoundTag());
        var persisted=root.getCompoundOrEmpty(field);
        if(!persisted.contains("deepvein_wallet"))persisted.put("deepvein_wallet",new CompoundTag());
        return persisted.getCompoundOrEmpty("deepvein_wallet");
    }
    static CompoundTag bucket(Player p,String id){
        var root=data(p);
        if(!root.contains(id))root.put(id,new CompoundTag());
        return root.getCompoundOrEmpty(id);
    }
    void checkpoint(Player p,int stake,long due){
        var n=data(p);
        if(due==0){n.remove("active");return;}
        CompoundTag active=new CompoundTag();active.putString("currency",c.identity);
        active.putInt("face",c.multi?stake:1);active.putLong("value",due);n.put("active",active);
    }
    static void archive(Player p){
        var n=data(p);if(!n.contains("active"))return;
        var ticket=n.getCompoundOrEmpty("active");long due=ticket.getLongOr("value",0L);
        int face=ticket.getIntOr("face",0);String id=ticket.getStringOr("currency","");
        if(due<=0||face<=0||due%face!=0||id.isBlank())throw new IllegalStateException("invalid settlement checkpoint");
        var dest=bucket(p,id);String k=Integer.toString(face);
        dest.putLong(k,Math.addExact(dest.getLongOr(k,0L),due));n.remove("active");
    }
    long pending(Player p){
        var n=bucket(p,c.identity);long v=0;
        for(int f:c.value)v=Math.addExact(v,n.getLongOr(""+f,0L));
        return v;
    }
    long deliver(Player p,int face,long due){
        if(due<=0||due%face!=0)return due;
        int i=Arrays.binarySearch(c.value,face);if(i<0)return due;
        ItemStack[] draft=p.getInventory().getNonEquipmentItems().toArray(ItemStack[]::new);
        long rest=add(draft,coins[i],due/face)*face;
        if(rest>0&&i+1<coins.length){
            // Try compressing only the award, never the player's pre-existing chips.
            var packed=p.getInventory().getNonEquipmentItems().toArray(ItemStack[]::new);
            long value=due;
            for(int k=coins.length-1;k>=i;k--){
                long n=value/c.value[k];value-=(n-add(packed,coins[k],n))*c.value[k];
            }
            if(value<rest){draft=packed;rest=value;}
        }
        if(rest<due)commit(p,draft);
        return rest;
    }
    long collect(Player p){
        archive(p);
        var n=bucket(p,c.identity);long received=0;
        for(int i=coins.length-1;i>=0;i--){
            int face=c.value[i];String key=""+face;long due=n.getLongOr(key,0L);
            if(due<=0)continue;
            long left=deliver(p,face,due);
            if(left==0)n.remove(key);else n.putLong(key,left);
            received=Math.addExact(received,due-left);
        }
        return received;
    }
    static void receipt(Player p,String line){
        var root=data(p);
        var list=root.getListOrEmpty("history");
        while(list.size()>=10)list.remove(0);
        list.add(net.minecraft.nbt.StringTag.valueOf(line));root.put("history",list);
    }
    static void history(ServerPlayer p){
        var list=data(p).getListOrEmpty("history");
        p.sendSystemMessage(Messages.render("鉱脈覚醒 ｜ 取引履歴 "+list.size()+"件（新しい順・金額は取引時点）"));
        for(int i=list.size()-1;i>=0;i--)p.sendSystemMessage(Messages.render(list.getStringOr(i,"")));
    }
    static void retry(ServerPlayer p,boolean verbose){
        if(House.seated(p)){if(verbose)House.tell(p,"精算後に受け取れます");return;}
        archive(p);
        Wallet w=House.wallet;
        if(w==null){if(verbose)House.tell(p,"通貨設定を確認してください");return;}
        long got=w.collect(p),left=w.pending(p);
        boolean other=data(p).keySet().stream().anyMatch(k->!k.equals("history")&&!k.equals(w.c.identity)&&!data(p).getCompoundOrEmpty(k).isEmpty());
        if(got>0){p.inventoryMenu.broadcastChanges();receipt(p,w.c.name+" ｜ 未受取から受取 "+got+" ／ 残り "+left);}
        if(verbose||got>0||left>0||other)p.sendSystemMessage(Messages.render("鉱脈覚醒 ｜ "+w.c.name+"  受取 "+got+" ／ 未受取 "+left+
            (left>0?"  空きを作って /deepveinclaim":"")+(other?"  別通貨の未受取あり（元の通貨設定で受取）":"")));
    }
}
