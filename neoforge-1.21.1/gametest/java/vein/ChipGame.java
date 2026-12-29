package vein;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import java.util.*;
import java.nio.file.*;

@GameTestHolder("deepvein")
@PrefixGameTestTemplate(false)
public class ChipGame {
    static final String FACES="""
            [economy]
            currency_mode=denomination
            currency_name=試験コイン
            auto_exchange=true
            [currency]
            1=minecraft:iron_nugget
            64=minecraft:iron_ingot
            4096=minecraft:iron_block
            [bet]
            allowed=1,64,4096
            default=1
            [features]
            prize_exchange=false
            achievements=true
            achievement_rewards=true
            """;
    static Path live(){return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("deepvein.ini");}
    static void restore(Path file)throws Exception{
        House.configure(live());
        Files.deleteIfExists(file);Files.deleteIfExists(file.getParent());
    }
    @GameTest(template="empty")
    public static void firstboot(GameTestHelper t) throws Exception {
        var path=Files.createTempDirectory("dv-start").resolve("deepvein.ini");
        var p=PrizeGame.player(t,"Visitor");
        try{
            House.configure(path);
            t.assertTrue(Files.mismatch(path,Path.of("../../../deepvein.example.ini"))==-1,"identical sample");
            var w=House.wallet;
            t.assertTrue(w!=null&&!w.c.multi&&w.coins[0]==Tables.TOKEN.get()&&Exchange.enabled&&Exchange.offers.size()==3
                &&Chips.flags.equals(Chips.DEFAULT_FEATURES),"standalone");
            var level=t.getLevel();var b=t.absolutePos(new BlockPos(2,1,2));
            var state=Tables.MACHINE.get().defaultBlockState().setValue(Tables.TALL,true);
            level.setBlockAndUpdate(b,state);state.getBlock().setPlacedBy(level,b,state,p,new ItemStack(Tables.CABINET.get()));
            var r=(Tables.Record)level.getBlockEntity(b);p.setPos(b.getX()+.5,b.getY(),b.getZ()-2);
            p.getInventory().items.set(3,new ItemStack(Tables.TOKEN.get(),20));
            var seat=House.sit(p,r);seat.command(Relay.PING);seat.command(Wire.NOTICE_OK);
            t.assertTrue(!seat.notice&&seat.m.setting==3&&seat.m.stake==1&&seat.m.unit==75,"seat defaults");
            seat.m.fire();seat.m.queue();
            t.assertTrue(seat.m.spins==1&&w.total(p,0)==18&&seat.m.ledger.reserved==1,"paid draw + reservation");
            long expected=19+Rules.payout(seat.m.run)/75;
            House.leave(p);Wallet.retry(p,false);
            t.assertTrue(!House.busy(r)&&w.total(p,0)==expected&&w.pending(p)==0,"settle with reserve");
            t.assertTrue(Exchange.transfer(p,0,3)==Prizes.OK&&w.total(p,0)==expected-5
                &&p.getInventory().countItem(Items.GOLD_INGOT)==2,"shop");
            House.configure(path);
            t.assertTrue(Files.readString(path).equals(Rules.defaultIni())&&House.wallet.total(p,0)==expected-5,"reload");
        }finally{House.leave(p);restore(path);}
        t.succeed();
    }
    @GameTest(template="empty")
    public static void configuredcurrency(GameTestHelper t) throws Exception {
        var path=Files.createTempDirectory("dv-wallet").resolve("deepvein.ini");
        try{
            var p=PrizeGame.player(t,"Cashier");
            String single=Rules.defaultIni().replace("deepvein:token","minecraft:iron_ingot");
            Files.writeString(path,single);
            House.configure(path);House.configure(path);
            p.getInventory().items.set(0,new ItemStack(Items.IRON_INGOT,3));
            t.assertTrue(Files.readString(path).equals(single)&&House.wallet.purchase(p,2,true,null,0)
                &&House.wallet.total(p,0)==1,"single currency");
            Files.writeString(path,FACES);House.configure(path);
            var w=House.wallet;
            t.assertTrue(w!=null&&w.c.initial==1&&w.c.auto&&!Exchange.enabled&&Chips.flags.achievements()&&Chips.flags.rewards(),"features");
            p.getInventory().items.set(0,new ItemStack(w.coins[2]));
            t.assertTrue(w.purchase(p,1,true,null,0)&&w.total(p,0)==4095&&w.total(p,1)==63&&w.total(p,64)==4032,"change");
            House.configure(path);
            t.assertTrue(Files.readString(path).equals(FACES)&&House.wallet.total(p,0)==4095,"no overwrite");
        }finally{restore(path);}
        t.succeed();
    }
    @GameTest(template="empty")
    public static void missingcurrency(GameTestHelper t) throws Exception {
        var path=Files.createTempDirectory("dv-missing").resolve("deepvein.ini");
        var p=PrizeGame.player(t,"Reserve");
        try{
            var w=new Wallet(Chips.DEFAULT);
            p.getInventory().items.set(0,new ItemStack(Tables.TOKEN.get(),15));
            w.checkpoint(p,1,7);
            for(String raw:List.of(Rules.defaultIni().replace("deepvein:token","sample:missing"),
                    FACES.replace("minecraft:iron_block","sample:absent").replace("prize_exchange=false","prize_exchange=true"))){
                Files.writeString(path,raw);House.configure(path);
                Wallet.retry(p,true);
                t.assertTrue(House.wallet==null&&!Exchange.enabled&&Exchange.transfer(p,0,3)!=Prizes.OK&&
                    w.total(p,0)==15&&w.pending(p)==7&&Files.readString(path).equals(raw),"no fallback");
            }
            Files.writeString(path,FACES);House.configure(path);Wallet.retry(p,false);
            t.assertTrue(w.pending(p)==7&&House.wallet.total(p,0)==0,"different currency");
            Files.writeString(path,Rules.defaultIni());House.configure(path);Wallet.retry(p,false);Wallet.retry(p,false);
            t.assertTrue(w.total(p,0)==22&&w.pending(p)==0,"restored once");
        }finally{restore(path);}
        t.succeed();
    }
    static Wallet wallet(boolean auto){
        return new Wallet(new Chips(true,auto,"試験",new TreeMap<>(Map.of(1,"minecraft:iron_nugget",64,"minecraft:iron_ingot",4096,"minecraft:iron_block")),new int[]{1,64,4096},64));
    }
    @GameTest(template="empty")
    public static void profiles(GameTestHelper t)throws Exception{
        var path=Files.createTempDirectory("dv-gifts").resolve("deepvein.ini");
        var p=PrizeGame.player(t,"Shopper");
        try{
            Files.writeString(path,FACES);House.configure(path);
            t.assertTrue(Chips.flags.equals(new Chips.Features(false,true,true))&&!Exchange.enabled&&Exchange.offers.isEmpty(),"switches");
            t.assertTrue(Exchange.transfer(p,10,0)==Prizes.OK,"free gift");
            t.assertTrue(Exchange.transfer(p,10,1)==Prizes.OK&&Exchange.transfer(p,10,3)!=Prizes.OK,"paid off only");
            Files.writeString(path,FACES.replace("achievement_rewards=true","achievement_rewards=false")
                .replace("prize_exchange=false","prize_exchange=true")+"[exchange]\noffer=minecraft:apple,30,1\n");
            House.configure(path);
            t.assertTrue(Exchange.transfer(p,10,2)==Prizes.DISABLED,"rewards off");
            p.getInventory().items.set(5,new ItemStack(Items.IRON_INGOT,1));
            t.assertTrue(Exchange.transfer(p,10,3)==Prizes.OK&&House.wallet.total(p,0)==34,"paid with change");
            for(int i=0;i<12;i++)Wallet.receipt(p,"#"+i);
            var restored=PrizeGame.player(t,"ChipI");restored.load(p.saveWithoutId(new CompoundTag()));
            var list=Wallet.data(restored).getList("history",net.minecraft.nbt.Tag.TAG_STRING);
            t.assertTrue(list.size()==10&&list.getString(0).equals("#2")&&Exchange.mask(restored)==3,"private history and trophies");
        }finally{restore(path);}
        t.succeed();
    }
    @GameTest(template="empty")
    public static void register(GameTestHelper t){
        for(String id:List.of("minecraft:wooden_sword","sample:missing","deepvein:machine","minecraft:air","deepvein:setting_key")){
            try{new Wallet(Chips.single(id));throw new AssertionError(id);}catch(IllegalArgumentException expected){}
        }
        var p=PrizeGame.player(t,"ChipA");var v=p.getInventory().items;var w=wallet(true);var exact=wallet(false);
        for(int j=0;j<v.size();j++)v.set(j,new ItemStack(Items.STONE,64));
        v.set(0,new ItemStack(w.coins[2],2));
        t.assertTrue(!w.purchase(p,1,true,null,0)&&w.total(p,0)==8192,"no room");
        v.set(1,new ItemStack(w.coins[0],64));
        t.assertTrue(w.purchase(p,64,true,null,0)&&w.total(p,0)==8192&&v.get(1).isEmpty(),"fallback");
        v.set(2,ItemStack.EMPTY);
        t.assertTrue(exact.usable(p,1)==0&&!exact.purchase(p,1,true,null,0),"exact only");
        t.assertTrue(w.purchase(p,1,true,null,0)&&w.total(p,64)==4032&&w.total(p,1)==63,"split");
        v.get(0).set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("variant"));
        t.assertTrue(w.total(p,0)==4095,"tags");
        for(int i=0;i<3;i++)v.set(i,new ItemStack(w.coins[0],64));
        t.assertTrue(w.total(p,0)==192,"before compression");
        v.set(0,new ItemStack(w.coins[1]));
        t.assertTrue(w.total(p,0)==192&&w.purchase(p,64,true,null,0)&&w.total(p,1)==128,"recount");
        t.assertTrue(w.deliver(p,1,4096)==0&&w.total(p,4096)==4096,"compressed award");
        t.assertTrue(!w.purchase(p,1,false,Items.APPLE,1)&&w.total(p,0)==4224,"order rollback");
        t.succeed();
    }
    @GameTest(template="empty")
    public static void resume(GameTestHelper t){
        var p=PrizeGame.player(t,"ChipB");var v=p.getInventory().items;var w=wallet(true);
        for(int j=0;j<v.size();j++)v.set(j,new ItemStack(Items.STONE,64));
        v.set(0,new ItemStack(w.coins[2],2));
        var l=new Rules.Ledger(4096,n->w.purchase(p,n,true,null,0),n->{});
        l.checkpoint=()->w.checkpoint(p,4096,l.due());
        l.reserve();l.start(new Machine.Ticket(true,false,5,0,2,0,7,false,true,false,false,-1,0));l.credit();
        var q=PrizeGame.player(t,"ChipC");q.load(p.saveWithoutId(new CompoundTag()));
        t.assertTrue(w.collect(q)==81920&&w.total(q,0)==86016&&w.collect(q)==0,"interrupted win");
        v.set(0,new ItemStack(Items.STONE,64));
        t.assertTrue(w.collect(p)==0&&w.pending(p)==81920,"full");
        var a=PrizeGame.player(t,"ChipD");a.load(p.saveWithoutId(new CompoundTag()));
        a.getInventory().items.set(0,ItemStack.EMPTY);
        t.assertTrue(new Wallet(Chips.DEFAULT).collect(a)==0&&w.pending(a)==81920,"different currency");
        t.assertTrue(w.collect(a)==81920&&w.pending(a)==0&&w.collect(a)==0&&w.total(a,4096)==81920,"once");
        t.succeed();
    }
    @GameTest(template="empty")
    public static void conservation(GameTestHelper t){
        var p=PrizeGame.player(t,"ChipE");var v=p.getInventory().items;var w=wallet(true);Random rnd=new Random(17);
        var hit=new Machine.Ticket(true,false,5,0,2,0,7,false,true,false,false,-1,0);
        var miss=new Machine.Ticket(false,false,-1,0,2,0,3,false,false,false,false,-1,0);
        for(int i=0;i<3000;i++){
            for(int j=0;j<v.size();j++)v.set(j,j<4?new ItemStack(w.coins[rnd.nextInt(3)],rnd.nextInt(65)):new ItemStack(Items.STONE,64));
            long expected=w.total(p,0);int face=w.c.bets[i%3],unit=new int[]{50,75,150}[rnd.nextInt(3)];
            var l=new Rules.Ledger(face,unit,n->w.purchase(p,n,true,null,0),n->{});
            l.checkpoint=()->w.checkpoint(p,face,l.due());
            for(int k=0;k<4;k++)if(l.reserve()&&rnd.nextBoolean()){
                boolean win=rnd.nextBoolean();l.start(win?hit:miss);expected+=((win?1500/unit:0)-1L)*face;
                while(l.remaining>0)l.credit();
            }
            l.close();w.collect(p);t.assertTrue(w.total(p,0)+w.pending(p)==expected,"conservation "+i);
            v.clear();w.collect(p);t.assertTrue(w.pending(p)==0&&w.collect(p)==0,"retry");
        }
        t.succeed();
    }
    @GameTest(template="empty")
    public static void controls(GameTestHelper t){
        var l=t.getLevel();var p=PrizeGame.player(t,"ChipF");var q=PrizeGame.player(t,"ChipG");
        var b=t.absolutePos(new BlockPos(2,1,2));var s=Tables.MACHINE.get().defaultBlockState().setValue(Tables.TALL,true);
        var old=House.wallet;
        try{
            House.wallet=wallet(true);
            l.setBlockAndUpdate(b,s);s.getBlock().setPlacedBy(l,b,s,p,new ItemStack(Tables.CABINET.get()));
            var r=(Tables.Record)l.getBlockEntity(b);
            t.assertTrue(r.savedBet==64,"default");
            var n=r.saveWithoutMetadata(t.getLevel().registryAccess());n.remove("CurrencyId");n.remove("StakeValue");n.putInt("Rate",2);
            House.wallet=new Wallet(Chips.DEFAULT);r.loadWithComponents(n,t.getLevel().registryAccess());r.reconcile();t.assertTrue(r.savedBet==5,"legacy");
            House.wallet=wallet(true);r.reconcile();t.assertTrue(r.savedBet==1&&r.migrated,"reset");
            p.setPos(b.getX()+.5,b.getY(),b.getZ()-2);q.setPos(p.position());
            var main=InteractionHand.MAIN_HAND;var off=InteractionHand.OFF_HAND;
            q.setItemInHand(main,new ItemStack(Tables.KEY.get()));Tables.access(l,b,q,main,false);
            t.assertTrue(House.editorId(q)==0&&!House.authorized(q,r)&&r.savedBet==1&&!House.seated(q),"owner");
            var up=l.getBlockState(b.above());
            for(Item unrelated:List.of(Items.STICK,Items.BLAZE_ROD,Tables.TOKEN.get())){
                p.setItemInHand(main,new ItemStack(unrelated));p.setItemInHand(off,new ItemStack(Tables.KEY.get()));
                up.useWithoutItem(l,p,new net.minecraft.world.phys.BlockHitResult(p.position(),net.minecraft.core.Direction.UP,b.above(),false));
                t.assertTrue(House.editorId(p)==0&&r.savedBet==1&&r.setting==3&&p.getMainHandItem().getCount()==1,"no shortcut");
                House.leave(p);
            }
            p.setItemInHand(main,new ItemStack(Tables.KEY.get()));
            Tables.access(l,b,p,main,false);
            long e=House.editorId(p);t.assertTrue(e!=0&&House.authorized(p,r),"key");
            House.input(p,new Relay.Input(e,Relay.NEW_RATE));
            House.input(p,new Relay.Input(e,Relay.NEW_SETTING));
            t.assertTrue(r.savedBet==64&&r.setting==4,"native controls");
            r.loadWithComponents(r.saveWithoutMetadata(t.getLevel().registryAccess()),t.getLevel().registryAccess());r.reconcile();
            t.assertTrue(r.savedBet==64&&r.setting==4&&p.getUUID().equals(r.owner),"saved");
            House.leave(p);Tables.access(l,b,p,main,false);e=House.editorId(p);
            p.setPos(b.getX()+10,b.getY(),b.getZ());
            House.input(p,new Relay.Input(e,Relay.NEW_RATE));
            t.assertTrue(e!=0&&House.editorId(p)==0&&r.savedBet==64,"distance");
            p.setPos(q.position());Tables.access(l,b,p,main,false);e=House.editorId(p);
            p.setItemInHand(main,new ItemStack(Items.STICK));
            House.input(p,new Relay.Input(e,Relay.NEW_SETTING));
            t.assertTrue(e!=0&&House.editorId(p)==0&&r.setting==4,"key removed");
            p.setItemInHand(main,new ItemStack(Tables.KEY.get()));Tables.access(l,b,p,main,false);e=House.editorId(p);
            House.stepRate(r);House.input(p,new Relay.Input(e,Relay.NEW_RATE));
            t.assertTrue(e!=0&&r.savedBet==4096&&House.editorId(p)==0,"stale manager rejected");
            Tables.access(l,b,p,main,false);e=House.editorId(p);
            House.sit(q,r);House.input(p,new Relay.Input(e,Relay.NEW_RATE));Tables.access(l,b,p,main,false);
            t.assertTrue(e!=0&&House.editorId(p)==0&&r.savedBet==4096&&House.busy(r),"busy");
        }finally{House.leave(p);House.leave(q);House.wallet=old;}
        t.succeed();
    }
}
