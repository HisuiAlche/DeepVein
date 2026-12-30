package vein;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

import net.neoforged.neoforge.registries.*;
import java.util.*;

final class Tables {
    static Block.Properties block(String name){
        return Block.Properties.of().setId(net.minecraft.resources.ResourceKey.create(Registries.BLOCK,net.minecraft.resources.Identifier.fromNamespaceAndPath("deepvein",name)));
    }
    static Item.Properties item(String name){
        return new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM,net.minecraft.resources.Identifier.fromNamespaceAndPath("deepvein",name)));
    }
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(Registries.BLOCK,"deepvein");
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(Registries.ITEM,"deepvein");
    static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"deepvein");
    static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,"deepvein");
    static final BooleanProperty TALL=BooleanProperty.create("tall");
    static final java.util.function.Supplier<Block> HEAD=BLOCKS.register("machine_head",()->new Part(false));
    static final java.util.function.Supplier<Block> COUNTER=BLOCKS.register("counter",()->new Part(true));
    static final java.util.function.Supplier<Item> METER=ITEMS.register("counter",()->new BlockItem(COUNTER.get(),item("counter").stacksTo(1)){
        @Override public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext c){
            var b=c.getClickedPos();var l=c.getLevel();
            if(l.getBlockState(b).is(HEAD.get()))b=b.below();
            if(!linked(l,b)||c.getPlayer()==null)return InteractionResult.PASS;
            var at=b.above(2);
            if(l.isOutsideBuildHeight(at)||!l.isEmptyBlock(at)||!l.getWorldBorder().isWithinBounds(at)||
               !l.mayInteract(c.getPlayer(),at)||!c.getPlayer().mayUseItemAt(at,Direction.UP,c.getItemInHand()))return InteractionResult.FAIL;
            return super.useOn(new net.minecraft.world.item.context.UseOnContext(c.getPlayer(),c.getHand(),
                new BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(b.above()).add(0,.5,0),Direction.UP,b.above(),false)));
        }
    });
    static final java.util.function.Supplier<Block> MACHINE=BLOCKS.register("machine",Table::new);
    static final java.util.function.Supplier<BlockEntityType<Record>> DATA=ENTITIES.register("machine",()->new BlockEntityType<>(Record::new,true,MACHINE.get()));
    static final java.util.function.Supplier<Item> CABINET=ITEMS.register("machine",()->new BlockItem(MACHINE.get(),item("machine").stacksTo(1)));
    static final java.util.function.Supplier<Item> KEY=ITEMS.register("setting_key",()->new Item(item("setting_key").stacksTo(1)){
        @Override public boolean doesSneakBypassUse(ItemStack stack,LevelReader world,BlockPos pos,Player p){
            return protectedPart(world.getBlockState(pos));
        }
    });
    static final java.util.function.Supplier<Item> TOKEN=ITEMS.register("token",()->new Item(item("token")));
    static void init(net.neoforged.bus.api.IEventBus bus){
        Decor.init();
        TABS.register("machines",()->CreativeModeTab.builder(CreativeModeTab.Row.TOP,0)
            .title(Component.translatable("category.deepvein")).icon(()->new ItemStack(CABINET.get()))
            .displayItems((params,out)->{out.accept(CABINET.get());out.accept(METER.get());out.accept(KEY.get());out.accept(TOKEN.get());for(var item:Decor.items)out.accept(item.get());}).build());

        BLOCKS.register(bus);ITEMS.register(bus);ENTITIES.register(bus);TABS.register(bus);
    }
    static final class Record extends BlockEntity {
        UUID owner, lastSeated; // server-only, never included in the public update tag
        Hall hall=new Hall();
        final BusinessDays days=BusinessDays.server();
        void roll(){
            if(days.advance()){saveHistory();sync();}
        }
        int todayWins(){return (int)Math.min(Integer.MAX_VALUE,days.window[0].wins);}
        boolean output;
        int visibleWins,visibleChain,visibleGap;
        void saveHistory(){if(level!=null&&!isRemoved()&&level.hasChunkAt(worldPosition))level.blockEntityChanged(worldPosition);}
        void sync(){
            if(level==null||level.isClientSide())return;
            if(visibleWins==todayWins()&&visibleChain==hall.current&&visibleGap==hall.todayGap())return;
            visibleWins=todayWins();visibleChain=hall.current;visibleGap=hall.todayGap();
            if(getBlockState().getValue(TALL)&&level.getBlockState(worldPosition.above(2)).is(COUNTER.get()))
                level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
        }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup){

            var n=new CompoundTag();n.putInt("Hits",todayWins());n.putInt("Chain",hall.current);n.putInt("Gap",hall.todayGap());return n;
        }
        @Override public void handleUpdateTag(net.minecraft.world.level.storage.ValueInput n){
            visibleWins=n.getIntOr("Hits",0);visibleChain=n.getIntOr("Chain",0);visibleGap=n.getIntOr("Gap",0);
        }
        @Override public void onDataPacket(net.minecraft.network.Connection connection,
                                           net.minecraft.world.level.storage.ValueInput input){
            // Live packets contain only the public display, just like the initial chunk tag.
            handleUpdateTag(input);
        }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
        @Override public void onLoad(){
            super.onLoad();
            if(level instanceof ServerLevel sl){
                House.loaded.add(this);reconcile();roll();sync();
                sl.scheduleTick(worldPosition,getBlockState().getBlock(),1);
            }
        }
        @Override public void setRemoved(){
            if(level instanceof ServerLevel)House.loaded.remove(this);
            super.setRemoved();
        }
        @Override public void onChunkUnloaded(){
            if(level instanceof ServerLevel)House.loaded.remove(this);
            super.onChunkUnloaded();
        }
        void power(boolean active){
            if(output==active)return;
            output=active;
            if(level!=null&&!isRemoved()&&level.hasChunkAt(worldPosition)){
                level.updateNeighborsAt(worldPosition,getBlockState().getBlock());
                if(getBlockState().getValue(TALL))level.updateNeighborsAt(worldPosition.above(),HEAD.get());
            }
        }
        int setting=3,rate=0;
        int savedBet;
        String savedCurrency="";
        long revision;
        boolean migrated,fromDisk;
        void applyBet(Chips c,int amount){
            savedBet=amount;savedCurrency=c.identity;rate=c.index(amount);
            revision++;
        }
        void reconcile(){
            if(House.wallet==null)return;
            Chips c=House.wallet.c;
            if(c.identity.equals(savedCurrency)&&c.index(savedBet)>=0){rate=c.index(savedBet);return;}
            int target=c.migrate(savedCurrency,savedBet,rate);
            if(!savedCurrency.isEmpty()||c.multi&&fromDisk){
                System.err.println("[Deep Vein] "+worldPosition+" Old stake / 旧掛け金 "+(savedCurrency.isEmpty()?Rules.BETS[rate]:savedBet)
                  +" → "+target+" (currency or stake changed, using minimum / 通貨変更または許可外のため最小額へ移行)");
                migrated=true;
            }
            applyBet(c,target);setChanged();
        }
        Record(BlockPos pos,BlockState state){super(DATA.get(),pos,state);hall.days=days;}
        @Override public void loadAdditional(net.minecraft.world.level.storage.ValueInput n){
            super.loadAdditional(n);fromDisk=true;
            Hall h=Hall.decode(n.getIntArray("History").orElseGet(()->new int[0]),true);hall=h==null?new Hall():h;
            hall.days=days;
            if(n.getLong("BusinessDay").isPresent())days.restore(n.getLongOr("BusinessDay",0L),
                new int[][]{n.getIntArray("Today").orElseGet(()->new int[0]),n.getIntArray("Yesterday").orElseGet(()->new int[0]),n.getIntArray("TwoDaysAgo").orElseGet(()->new int[0])});
            lastSeated=n.read("LastSeated",net.minecraft.core.UUIDUtil.CODEC).orElse(null);
            output=false;owner=n.read("Owner",net.minecraft.core.UUIDUtil.CODEC).orElse(null);
            setting=n.getIntOr("Setting",0);rate=n.getIntOr("Rate",0);
            if(setting<1||setting>Rules.ODDS.length)setting=3;
            if(rate<0||rate>=Rules.BETS.length)rate=0;
            savedCurrency=n.getStringOr("CurrencyId","");savedBet=n.getIntOr("StakeValue",0);migrated=n.getBooleanOr("BetMigrated",false);
        }
        @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput n){
            super.saveAdditional(n);n.putIntArray("History",hall.snapshot());if(owner!=null)n.store("Owner",net.minecraft.core.UUIDUtil.CODEC,owner);
            if(lastSeated!=null)n.store("LastSeated",net.minecraft.core.UUIDUtil.CODEC,lastSeated);
            n.putLong("BusinessDay",days.date);
            n.putIntArray("Today",days.window[0].snapshot());
            n.putIntArray("Yesterday",days.window[1].snapshot());
            n.putIntArray("TwoDaysAgo",days.window[2].snapshot());
            n.putInt("Setting",setting);
            if(savedCurrency.isEmpty())n.putInt("Rate",rate);
            else {n.putString("CurrencyId",savedCurrency);n.putInt("StakeValue",savedBet);n.putBoolean("BetMigrated",migrated);}
        }

    }
    static boolean protectedPart(BlockState s){return s.is(MACHINE.get())||s.is(HEAD.get())||s.is(COUNTER.get());}
    static boolean room(Level l,BlockPos b,Player p){
        return !l.isOutsideBuildHeight(b)&&l.getWorldBorder().isWithinBounds(b)&&l.isEmptyBlock(b)
            &&l.isUnobstructed(HEAD.get().defaultBlockState(),b,CollisionContext.empty())
            &&p.mayUseItemAt(b,Direction.UP,p.getMainHandItem())&&l.mayInteract(p,b);
    }
    static boolean head(Level l,BlockPos b,BlockState s){
        return l.setBlockAndUpdate(b.above(),HEAD.get().defaultBlockState().setValue(HORIZONTAL_FACING,s.getValue(HORIZONTAL_FACING)));
    }
    static boolean linked(BlockGetter l,BlockPos b){
        var s=l.getBlockState(b);
        return s.is(MACHINE.get())&&s.getValue(TALL)&&l.getBlockState(b.above()).is(HEAD.get());
    }
    static InteractionResult access(Level l,BlockPos b,Player user,InteractionHand hand,boolean counter){
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(!counter&&user.getMainHandItem().is(METER.get()))return InteractionResult.PASS;
        if(user instanceof ServerPlayer p&&l.getBlockEntity(b) instanceof Record r){
            boolean key=p.getMainHandItem().is(KEY.get())&&p.isShiftKeyDown();
            if(counter){
                if(key){
                    if(!House.authorized(p,r))House.tell(p,"設置者・設定変更キー・空席を確認してください");
                    else if(l.getBlockState(b.above(2)).is(COUNTER.get())&&l.removeBlock(b.above(2),false))
                        House.give(p,METER.get(),1);
                }else if(House.near(p,r))House.sendReport(p,r);
            }else if(key&&House.authorized(p,r)&&!linked(l,b)){
                if(!room(l,b.above(),p))House.tell(p,"上の1マスを空けてから再度お試しください");
                else{
                    var old=r.getBlockState();
                    l.setBlockAndUpdate(b,old.setValue(TALL,true));
                    if(head(l,b,old))House.tell(p,"2段筐体に更新しました");
                    else l.setBlockAndUpdate(b,old);
                }
            }else House.open(p,r);
        }
        return InteractionResult.SUCCESS;
    }
    static final class Table extends Block implements EntityBlock {
        Table(){
            super(Tables.block("machine").strength(-1,3600000).noOcclusion().lightLevel(s->6).pushReaction(PushReaction.BLOCK));
            registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH).setValue(TALL,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(HORIZONTAL_FACING,TALL);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){
            var p=c.getPlayer();
            return p==null||!room(c.getLevel(),c.getClickedPos().above(),p)?null:
                defaultBlockState().setValue(HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite()).setValue(TALL,true);
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new Record(pos,s);}
        @Override public void setPlacedBy(Level l,BlockPos b,BlockState s,LivingEntity entity,ItemStack stack){
            if(s.getValue(TALL)&&(!l.isEmptyBlock(b.above())||!head(l,b,s)))l.setBlockAndUpdate(b,s.setValue(TALL,false));
            if(entity instanceof ServerPlayer p&&l.getBlockEntity(b) instanceof Record r){
                r.owner=p.getUUID();r.setting=3;r.rate=0;r.migrated=false;
                if(House.wallet!=null)r.applyBet(House.wallet.c,House.wallet.c.initial);
                r.setChanged();
                House.tell(p,"設置完了  ｜  右クリックで遊技  ・  設定変更キーで管理");
            }
        }
        @Override public InteractionResult useWithoutItem(BlockState s,Level l,BlockPos b,Player p,BlockHitResult ray){
            var hand=InteractionHand.MAIN_HAND;
            return access(l,b,p,hand,false);
        }
        @Override public boolean isSignalSource(BlockState s){return true;}
        @Override public int getSignal(BlockState s,BlockGetter l,BlockPos b,Direction side){
            return l.getBlockEntity(b) instanceof Record r&&r.output?15:0;
        }
        @Override public void tick(BlockState s,ServerLevel l,BlockPos b,net.minecraft.util.RandomSource random){
            l.updateNeighborsAt(b,this);
            if(s.getValue(TALL))l.updateNeighborsAt(b.above(),HEAD.get());
        }
        @Override public void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos b,boolean moving){
            if(!l.getBlockState(b).is(this)&&s.getValue(TALL)&&l.getBlockState(b.above()).is(HEAD.get()))
                l.removeBlock(b.above(),false);
            super.affectNeighborsAfterRemoval(s,l,b,moving);
        }
    }
    static final class Part extends Block {
        final boolean meter;
        Part(boolean meter){
            super(Tables.block(meter?"counter":"machine_head").strength(-1,3600000).noOcclusion().lightLevel(s->8).pushReaction(PushReaction.BLOCK));
            this.meter=meter;
            registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(HORIZONTAL_FACING);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){
            var l=c.getLevel();var b=c.getClickedPos().below(2);
            if(!meter||!linked(l,b)||!l.isEmptyBlock(c.getClickedPos())||!(l.getBlockEntity(b) instanceof Record r))return null;
            if(!l.isClientSide()&&(!(c.getPlayer() instanceof ServerPlayer p)||!p.getUUID().equals(r.owner)||House.busy(r)))return null;
            return defaultBlockState().setValue(HORIZONTAL_FACING,r.getBlockState().getValue(HORIZONTAL_FACING));
        }
        @Override public void setPlacedBy(Level l,BlockPos b,BlockState s,LivingEntity entity,ItemStack stack){
            if(meter&&!l.isClientSide()&&l.getBlockEntity(b.below(2)) instanceof Record r){
                r.roll();r.visibleWins=-1;r.sync();
            }
        }
        @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos b,CollisionContext ctx){
            if(!meter)return box(0,0,0,16,16,16);
            return s.getValue(HORIZONTAL_FACING).getAxis()==Direction.Axis.Z?box(0,0,2,16,9,14):box(2,0,0,14,9,16);
        }
        @Override public InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult ray){
            var hand=InteractionHand.MAIN_HAND;
            var b=pos.below(meter?2:1);
            if(!linked(l,b))return InteractionResult.PASS;
            return access(l,b,p,hand,meter);
        }
        @Override public boolean isSignalSource(BlockState s){return !meter;}
        @Override public int getSignal(BlockState s,BlockGetter l,BlockPos b,Direction side){
            return !meter&&l.getBlockEntity(b.below()) instanceof Record r&&r.output?15:0;
        }
        @Override public void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos b,boolean moving){
            if(!meter&&!l.getBlockState(b).is(this)){
                if(l.getBlockState(b.above()).is(COUNTER.get()))l.removeBlock(b.above(),false);
                var base=l.getBlockState(b.below());
                if(base.is(MACHINE.get())&&base.getValue(TALL))l.setBlockAndUpdate(b.below(),base.setValue(TALL,false));
            }
            super.affectNeighborsAfterRemoval(s,l,b,moving);
        }
    }
}
