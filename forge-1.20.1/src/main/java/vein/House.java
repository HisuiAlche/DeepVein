package vein;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import static vein.Relay.*;

@Mod.EventBusSubscriber(modid="deepvein")
public final class House {
    private static final Map<UUID,Seat> seats=new HashMap<>();
    static final Set<Tables.Record> loaded=new HashSet<>();
    private record Editor(Tables.Record table,long id,long date,long spins,long revision){}
    private static final Map<UUID,Editor> editors=new HashMap<>();
    static Wallet wallet;
    static String currency;
    static boolean seated(ServerPlayer p){return seats.containsKey(p.getUUID());}
    private static int unit=Rules.UNIT;
    private static long serial;
    @SubscribeEvent public static void start(ServerStartingEvent event){
        BusinessDays.schedule=BusinessDays.DEFAULT;BusinessDays.next=0;
        configure(FMLPaths.CONFIGDIR.get().resolve("deepvein.ini"));
        for(var table:loaded)table.reconcile();
    }
    static void configure(java.nio.file.Path path){
        wallet=null;currency="INI エラー";unit=Rules.UNIT;Chips.flags=Chips.DEFAULT_FEATURES;
        try{
            var config=Rules.load(path);unit=config.unit();
            wallet=new Wallet(config.chips());currency=wallet.c.name;
        }catch(Exception ex){System.err.println("[Deep Vein] Payments disabled. Check config/deepvein.ini / 決済停止: "+ex);}
        Exchange.load(path);
    }
    @SubscribeEvent public static void commands(net.minecraftforge.event.RegisterCommandsEvent e){
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("deepveinhistory").executes(ctx->{
            Wallet.history(ctx.getSource().getPlayerOrException());return 1;
        }));
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("deepveinclaim").executes(ctx->{
            Wallet.retry(ctx.getSource().getPlayerOrException(),true);return 1;
        }));
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p)Wallet.retry(p,false);
    }
    @SubscribeEvent public static void stop(ServerStoppingEvent event){
        for(Seat s:new ArrayList<>(seats.values()))s.close();
        editors.clear();loaded.clear();Exchange.open.clear();wallet=null;
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)leave(p);
    }
    @SubscribeEvent public static void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p)leave(p);
    }
    static void leave(ServerPlayer p){
        Exchange.open.remove(p.getUUID());
        editors.remove(p.getUUID());
        Seat s=seats.get(p.getUUID());if(s!=null)s.close();
    }
    @SubscribeEvent public static void protect(BlockEvent.BreakEvent e){
        if(Tables.protectedPart(e.getState()))e.setCanceled(true);
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        if(BusinessDays.boundary(System.currentTimeMillis()))
            for(Tables.Record r:new ArrayList<>(loaded))if(!r.isRemoved())r.roll();
        if(!seats.isEmpty())for(Seat s:new ArrayList<>(seats.values()))s.tick();
    }
    static void tell(ServerPlayer p,String s){p.displayClientMessage(Messages.render("鉱脈覚醒  ｜  "+s),true);}
    static boolean near(ServerPlayer p,Tables.Record r){
        var b=r.getBlockPos();
        return !r.isRemoved()&&p.isAlive()&&!p.isSpectator()&&p.serverLevel()==r.getLevel()
            &&p.distanceToSqr(b.getX()+.5,b.getY()+.5,b.getZ()+.5)<=36
            &&p.serverLevel().hasChunkAt(b)&&p.serverLevel().getBlockEntity(b)==r;
    }
    static boolean busy(Tables.Record r){
        for(Seat s:seats.values())if(s.table==r)return true;
        return false;
    }
    static boolean authorized(ServerPlayer p,Tables.Record r){
        return near(p,r)&&Rules.manager(r.owner,p.getUUID(),p.getMainHandItem().is(Tables.KEY.get()),busy(r));
    }
    static void sendReport(ServerPlayer p,Tables.Record r){
        r.roll();
        var pages=r.days.pages(r.hall,BusinessDays.schedule.caption());
        Relay.bus.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(()->p),new ReportData(pages));
    }
    static void celebrate(Tables.Record r){
        if(Rules.celebration==0||!(r.getLevel() instanceof net.minecraft.server.level.ServerLevel level))return;
        BlockPos b=r.getBlockPos();
        int height=r.getBlockState().getValue(Tables.TALL)?(level.getBlockState(b.above(2)).is(Tables.COUNTER.get())?26:20):10;
        var fx=new Room(b.asLong(),FIREWORK|height,0);
        for(ServerPlayer other:level.players()){
            if(other.hasDisconnected()||other.distanceToSqr(b.getX()+.5,b.getY()+1,b.getZ()+.5)>Rules.celebration*Rules.celebration)continue;
            send(other,fx);
            if(Rules.notifyTen)tell(other,"✦ 星脈RUSH  10連達成！  ✦");
        }
    }
    static long editorId(ServerPlayer p){
        Editor editor=editors.get(p.getUUID());return editor==null?0:editor.id();
    }
    static void manage(ServerPlayer p,Tables.Record r){
        r.reconcile();
        int[] a=new int[RelayState.SIZE];a[72]=wallet==null?0:r.savedBet;
        a[98]=wallet!=null&&wallet.c.multi?1:0;a[99]=r.migrated?1:0;a[74]=r.setting;a[87]=unit;
        r.roll();
        Editor old=editors.get(p.getUUID());
        long session=old!=null&&old.table()==r?old.id():++serial;
        editors.put(p.getUUID(),new Editor(r,session,r.days.date,r.hall.spins,r.revision));
        a[75]=(int)r.days.date;
        send(p,new Frame(MANAGE,session,r.getBlockPos().asLong(),0,currency,a));
    }
    static void stepRate(Tables.Record r){
        r.reconcile();Chips c=wallet.c;
        r.applyBet(c,c.bets[(r.rate+1)%c.bets.length]);r.migrated=false;
    }
    static void open(ServerPlayer p,Tables.Record r){
        if(!near(p,r)||seats.containsKey(p.getUUID()))return;
        Exchange.open.remove(p.getUUID());
        if(busy(r)){tell(p,"ほかのプレイヤーが遊技中です");return;}
        if(p.getMainHandItem().is(Tables.KEY.get())){
            if(authorized(p,r)){editors.remove(p.getUUID());manage(p,r);}else tell(p,"この台を管理できるのは設置者だけです");
            return;
        }
        editors.remove(p.getUUID());
        if(wallet==null){tell(p,"サーバーの deepvein.ini を確認してください");return;}
        r.roll();r.reconcile();Wallet.retry(p,false);
        sit(p,r).publish(OPEN);
    }
    static Seat sit(ServerPlayer p,Tables.Record r){
        Seat seat=new Seat(p,r);seats.put(p.getUUID(),seat);return seat;
    }
    static void give(ServerPlayer p,Item item,int count){
        while(count>0){
            int n=Math.min(count,item.getMaxStackSize());count-=n;
            ItemStack s=new ItemStack(item,n);
            // Inventory.add can void excess in creative mode. Insert explicitly
            // into the same 36 slots used for debiting and drop any remainder.
            var slots=p.getInventory().items;
            for(ItemStack dest:slots){
                if(s.isEmpty())break;
                if(!dest.isEmpty()&&ItemStack.isSameItemSameTags(dest,s)){
                    int transfer=Math.min(s.getCount(),Math.max(0,dest.getMaxStackSize()-dest.getCount()));
                    dest.grow(transfer);s.shrink(transfer);
                }
            }
            for(int j=0;j<slots.size()&&!s.isEmpty();j++)
                if(slots.get(j).isEmpty())slots.set(j,s.split(s.getCount()));
            if(!s.isEmpty()){
                var drop=p.drop(s,false);
                if(drop!=null)drop.setTarget(p.getUUID());
            }
        }
        p.getInventory().setChanged();p.inventoryMenu.broadcastChanges();
    }
    static void input(ServerPlayer p,Input msg){
        Seat seat=seats.get(p.getUUID());int k=msg.key();
        if(seat!=null){
            if(seat.id!=msg.id()||seat.player!=p)return;
            if(k==LEAVE||!near(p,seat.table)){seat.close();return;}
            seat.command(k);return;
        }
        Editor editor=editors.get(p.getUUID());
        if(editor==null||msg.id()!=editor.id())return;
        Tables.Record r=editor.table();
        if(k==LEAVE){editors.remove(p.getUUID());return;}
        if(!authorized(p,r)||editor.revision()!=r.revision){
            editors.remove(p.getUUID());
            send(p,new Frame(CLOSE,msg.id(),msg.id(),0,"",new int[RelayState.SIZE]));
            tell(p,"設定の変更または権限を確認し、開き直してください");return;
        }
        switch(k){
            case NEW_SETTING->{r.setting=1+r.setting%Rules.ODDS.length;r.revision++;}
            case NEW_RATE->{if(wallet!=null)stepRate(r);else tell(p,"通貨設定が無効です");}
            case RESET_TODAY->{
                r.roll();
                if(editor.date()!=r.days.date||editor.spins()!=r.hall.spins){
                    tell(p,"営業日または記録が変わりました。リセットは行っていません");
                }else{
                    r.days.reset();r.sync();tell(p,"当日分をリセットしました。前日・前々日と生涯累計は維持されます");
                }
            }
            case REMOVE->{
                editors.remove(p.getUUID());
                boolean counter=Tables.linked(p.serverLevel(),r.getBlockPos())&&p.serverLevel().getBlockState(r.getBlockPos().above(2)).is(Tables.COUNTER.get());
                if(p.serverLevel().removeBlock(r.getBlockPos(),false)){
                    if(counter)give(p,Tables.METER.get(),1);
                    give(p,Tables.CABINET.get(),1);tell(p,"台を回収しました");
                }
                send(p,new Frame(CLOSE,msg.id(),msg.id(),0,"",new int[RelayState.SIZE]));return;
            }
            default->{return;}
        }
        r.setChanged();manage(p,r);
    }
    static final class Seat {
        final long id=++serial;
        final ServerPlayer player;
        final Tables.Record table;
        final BlockPos pos;
        final int face;
        final Wallet cash=wallet;
        final Machine m=new Machine(new java.security.SecureRandom().nextLong());
        final Watch<ServerPlayer> watch=new Watch<>();
        final Hall.Edges edges=new Hall.Edges();
        final int[] cues=new int[6];
        int count,age,since,inputs,idle;
        boolean ready,notice;
        Seat(ServerPlayer p,Tables.Record r){
            player=p;table=r;pos=r.getBlockPos();
            notice=!p.getUUID().equals(r.lastSeated);
            face=r.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).get2DDataValue();
            m.mount();m.hall=r.hall;m.hall.dirty=r::saveHistory;
            m.journal.attach(p.serverLevel().getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT),
                    p.getUUID(),p.serverLevel().dimension().location().toString(),pos.asLong());
            r.reconcile();m.unit=unit;m.setting=r.setting;m.stake=r.savedBet;
            m.multi=cash.c.multi;m.exactOnly=m.multi&&!cash.c.auto;
            m.journal.achievements=Chips.flags.achievements();
            m.ledger=new Rules.Ledger(m.stake,unit,this::take,n->{});
            m.ledger.checkpoint=()->cash.checkpoint(player,m.stake,m.ledger.due());funds();
            m.fx=i->{if(i==39){Arrays.fill(cues,0);count=0;}
                if(count<6)cues[count++]=i+1;else if(i<40||i>42)cues[5]=i+1;};
        }
        boolean take(int value){
            if(!cash.purchase(player,value,true,null,0)){
                m.noRoom=cash.usable(player,value)>=value;
                tell(player,m.noRoom?"お釣りの空きが足りません":m.exactOnly?"指定額面が不足しています":"残高不足");
                return false;
            }
            m.noRoom=false;player.inventoryMenu.broadcastChanges();return true;
        }
        void funds(){
            m.refresh();long now=cash.total(player,0);
            if(now!=m.total)m.noRoom=false;
            m.total=now;m.balance=m.exactOnly?cash.usable(player,m.stake):now;
        }
        void command(int k){
            if(k==PING){since=0;ready=true;return;}
            if(notice){
                // Input already passed seat id, sender and proximity checks.
                if(ready&&k==Wire.NOTICE_OK){
                    table.lastSeated=player.getUUID();
                    table.setChanged();
                    notice=false;idle=0;
                }
                return;
            }
            if(k==Wire.NOTICE_OK)return;
            if(!ready||(++inputs>32&&k!=STOP_FIRE&&k!=ASK))return;
            if(k==ASK||k==RESUME){m.ask(k==ASK);idle=0;return;}
            if(m.checking||m.custom.receive(k))return;
            funds();
            if(k>=POWER+5&&k<=POWER+100){m.setPower(k-POWER);return;}
            switch(k){
                case STOP_FIRE->m.release();
                case PUSH_ONLY->{if(m.pushable())m.trigger();}
                case 32,10->{if(!m.pushable())m.trigger();}
                case 37,39,'A'->m.command(k);
            }
        }
        void tick(){
            if(!near(player,table)||++since>120||player.hasDisconnected()){close();return;}
            inputs=0;if(!ready)return;
            if(notice){if(++idle>1200)close();return;}
            if(m.checking&&++idle>1200){close();return;}
            funds();
            int before=m.journal.record;
            m.update(50);age++;
            if(Chips.flags.achievements()&&Chips.flags.rewards()&&!m.journal.failed&&m.journal.record>before)
                for(int i=0;i<3;i++)if(before<Prizes.GOAL[i]&&m.journal.record>=Prizes.GOAL[i]&&(Exchange.mask(player)&(1<<i))==0)
                    player.sendSystemMessage(Messages.render("§6◆ "+Prizes.GOAL[i]+"連達成！ §b"+Prizes.NAME[i]+" §fを景品交換所で受け取れます"));
            if(edges.power(m.hall.signal))table.power(edges.powered);
            if(edges.ten(m.hall.current))celebrate(table);
            table.sync(); // Only changed values on mounted counters are sent.
            publish(FRAME);
        }
        void publish(int kind){
            boolean live=!m.checking&&(m.playing()||count>0);
            funds();int[] a=RelayState.capture(m,live,cues);a[74]=-1;
            if(kind==OPEN&&notice)a[RelayState.SEAT_NOTICE]=1;
            send(player,new Frame(kind,id,pos.asLong(),face,kind==OPEN?cash.c.name:"",a));
            if(Rules.guestRadius>0){
                int state=Rules.guestDisplay&&table.getBlockState().getValue(Tables.TALL)?Watch.scene(m,live):(live?AUDIO:0);
                if(watch.due(state,cues,age))broadcast(state);
            }
            Arrays.fill(cues,0);count=0;
        }
        void broadcast(int state){
            if(Rules.guestRadius==0)return;
            var level=player.serverLevel();
            double x=pos.getX()+.5,y=pos.getY()+.5,z=pos.getZ()+.5;
            int limit=Rules.guestRadius*Rules.guestRadius;
            if(state>0&&watch.scan(age)){
                for(ServerPlayer other:level.players()){
                    if(other!=player&&other.distanceToSqr(x,y,z)<limit&&!seats.containsKey(other.getUUID()))
                        watch.viewers.add(other);
                }
            }
            Room msg=null;
            for(ServerPlayer other:watch.viewers){
                if(other.hasDisconnected()||other.serverLevel()!=level||other.distanceToSqr(x,y,z)>=limit||seats.containsKey(other.getUUID()))continue;
                if(msg==null)msg=new Room(pos.asLong(),state|(face<<3),state==0?0:watch.effects);
                send(other,msg);
            }
            watch.clear();
            if(state==0)watch.viewers.clear();
        }
        void close(){
            if(!seats.remove(player.getUUID(),this))return;
            if(notice||!ready){
                // No play or purchase was possible. Avoid a spurious zero settlement.
                m.hall.dirty=()->{};
                if(!player.hasDisconnected()){
                    int[] stop=new int[RelayState.SIZE];stop[0]=RelayState.STOP;
                    send(player,new Frame(CLOSE,id,pos.asLong(),face,"",stop));
                }
                return;
            }
            table.power(false);m.hall.close(m);m.hall.dirty=()->{};
            if(!table.isRemoved())table.sync();
            long returned=m.ledger.due();
            cash.checkpoint(player,m.stake,returned);
            m.ledger.close();
            long delivered=cash.collect(player),left=cash.pending(player);
            String receipt=cash.c.name+" ｜ 精算換算 "+m.physical(returned)+(m.multi?"（通常 "+returned+" 相当）":"")+
                    "  投入 "+m.amount(m.ledger.invested)+"  収支 "+m.amount(returned-m.ledger.invested)+
                    "  今回受取（前回分含む） "+m.amount(delivered)+(left>0?"  未受取 "+m.amount(left):"");
            if(returned>0||m.ledger.invested>0)Wallet.receipt(player,receipt);
            if(!player.hasDisconnected()){
                player.inventoryMenu.broadcastChanges();
                player.sendSystemMessage(Messages.render("鉱脈覚醒 ｜ "+receipt+(left>0?"  空きを作って /deepveinclaim":"")));
            }
            int[] a=new int[RelayState.SIZE];a[0]=RelayState.STOP;
            if(!player.hasDisconnected())send(player,new Frame(CLOSE,id,pos.asLong(),face,"",a));
            if(watch.last!=0)broadcast(0);
        }
    }
}
