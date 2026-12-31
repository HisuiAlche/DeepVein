package vein;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.client.input.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.*;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import java.awt.image.DataBufferInt;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import java.util.*;


@Mod("deepvein")
public final class DeepVein {
    public DeepVein(net.neoforged.bus.api.IEventBus bus) {Tables.init(bus); bus.addListener(Relay::init);}

    @EventBusSubscriber(modid="deepvein",value=Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent public static void renders(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event){
            event.registerBlockEntityRenderer(Tables.DATA.get(),ctx->new Console.LED());
        }
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event){
            event.register(Events.instance.open);

        }
    }
    @EventBusSubscriber(modid="deepvein",value=Dist.CLIENT)
    public static final class Events {
        static final Console instance=new Console();
        @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
            instance.tick(Minecraft.getInstance());
        }
    }
}

final class Console {
    final KeyMapping open=new KeyMapping("key.deepvein.open",GLFW.GLFW_KEY_J,KeyMapping.Category.register(Identifier.fromNamespaceAndPath("deepvein","controls")));


    private final SoundLevels audio=SoundLevels.load(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("deepvein-audio.properties"));
    private Machine machine;
    private Dashboard show;
    private ClientLevel world;
    private long last,paint,nextPing,seat;
    private boolean dirty;
    private String currency="";
    private final Map<Long,Guest> guests=new HashMap<>();
    private final Surface local=new Surface();
    private long heard=Long.MIN_VALUE;
    private static final Identifier[] CARDS={null,card(1),card(2),card(3),card(4)};
    static Identifier card(int i){return Identifier.fromNamespaceAndPath("deepvein","textures/block/status"+i+".png");}
    private static final class Guest {
        Vec3 point;Direction facing;long time;int state;
        final ArrayDeque<Integer> sounds=new ArrayDeque<>();
    }
    private final ArrayDeque<Wave> waves=new ArrayDeque<>();
    static final class Wave{BlockPos pos;double height;int age;}
    Console(){
        Relay.shop=c->{
            Minecraft mc=Minecraft.getInstance();
            if(world==null||world!=mc.level||mc.player==null)return;
            if(c.result()==Prizes.INVALID){
                if(mc.screen instanceof ShopScreen)mc.setScreen(null);
                mc.gui.setOverlayMessage(Component.literal(Lang.local(Prizes.STATUS[Prizes.INVALID])),true);return;
            }
            if(c.index()==-1){
                if(mc.screen==null)mc.setScreen(new ShopScreen(c));
                else net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Relay.Order(c.nonce(),-1));
            }else if(mc.screen instanceof ShopScreen screen)screen.receive(c);
            else net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Relay.Order(c.nonce(),-1));
        };
        Relay.receive=this::incoming;Relay.ambient=this::room;
        Relay.report=data->{
            var mc=Minecraft.getInstance();
            if(world!=null&&world==mc.level&&mc.player!=null&&mc.screen==null)
                mc.setScreen(new Report(data.pages()));
        };
    }
    // machine_head's reels are centered at y=8/16, one block above the base.
    private static final double CARD_Y=1.5, CARD_DEPTH=.384;
    void room(Relay.Room r){
        var mc=Minecraft.getInstance();
        if(world==null||mc.level!=world||mc.player==null)return;
        if((r.flags()&Relay.FIREWORK)!=0){
            if(waves.size()<12){
                Wave w=new Wave();w.pos=BlockPos.of(r.pos());w.height=(r.flags()&31)*.1;waves.add(w);
            }
            return;
        }
        int state=r.flags()&7;
        if(state==0){guests.remove(r.pos());return;}
        if(state>Relay.AUDIO||(!guests.containsKey(r.pos())&&guests.size()>=32))return;
        var e=guests.computeIfAbsent(r.pos(),k->new Guest());
        e.facing=Direction.from2DDataValue((r.flags()>>3)&3);
        e.point=Vec3.atBottomCenterOf(BlockPos.of(r.pos())).add(CARD_DEPTH*e.facing.getStepX(),CARD_Y,CARD_DEPTH*e.facing.getStepZ());
        e.state=state;e.time=System.nanoTime();
        for(int n=r.effects();n!=0&&e.sounds.size()<12;n>>>=8){
            int id=(n&255)-1;if(Sfx.audibleNearby(id))e.sounds.add(id);
        }
    }
    static void input(long id,int key){net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Relay.Input(id,key));}
    private void incoming(Relay.Frame msg){
        Minecraft mc=Minecraft.getInstance();var data=msg.state();
        if(world==null||world!=mc.level||mc.player==null)return;
        if(msg.kind()==Relay.CLOSE){
            if(mc.screen instanceof Manager manager&&manager.id==msg.id()||
                mc.screen instanceof Panel&&seat==msg.id())mc.setScreen(null);
            return;
        }
        if(msg.kind()==Relay.MANAGE){
            if(mc.screen instanceof Manager manager&&manager.id==msg.id())manager.update(msg);
            else if(mc.screen==null)mc.setScreen(new Manager(msg));
            return;
        }
        if(!RelayState.valid(data))return;
        if(msg.kind()==Relay.OPEN){
            if(mc.screen!=null){input(msg.id(),Relay.LEAVE);return;}
            Sfx.stop();heard=Long.MIN_VALUE;seat=msg.id();currency=msg.token();
            machine=new Machine(1);machine.mount();machine.client(mc.player.getUUID());machine.audio=audio;audio.close();machine.allowAudio=true;
            machine.remote=k->input(msg.id(),k);
            show=new Dashboard();show.token=currency;dirty=true;nextPing=0;mc.setScreen(new Panel());
            input(seat,Relay.PING);
            if(data[RelayState.SEAT_NOTICE]==1){
                show.notice=()->{input(msg.id(),Wire.NOTICE_OK);machine.custom.send(machine);};
            }else machine.custom.send(machine);
        }
        if(msg.kind()==Relay.OPEN||msg.kind()==Relay.FRAME){
            if(seat!=msg.id()||!(mc.screen instanceof Panel)||machine==null)return;
            RelayState.apply(data,machine);dirty=true;
            for(int i=49;i<55;i++)if(data[i]>0)machine.playLocal(data[i]-1);
            machine.ambience();return;
        }
    }
    void tick(Minecraft mc){
        if(Lang.select(mc.getLanguageManager().getSelected())){
            dirty=true;
            if(mc.screen instanceof Report report)report.painted=-1;
            if(mc.screen instanceof ShopScreen shop)shop.view.dirty=true;
            if(mc.screen instanceof Manager manager)manager.labels();
        }
        if(!Lang.ja()&&!guests.isEmpty())for(int i=1;i<=4;i++){
            Surface surface=translated[i];
            if(surface.texture==null||surface.texture.getPixels()==null)surface.upload(Card.caption(i));
        }
        long now=System.nanoTime();
        if(world!=mc.level){
            local.clear(mc);guests.clear();waves.clear();Sfx.stop();heard=Long.MIN_VALUE;
            world=mc.level;machine=null;show=null;paint=nextPing=seat=0;
        }
        if(mc.level==null||mc.player==null)return;
        if(!waves.isEmpty())waves.removeIf(w->{
            if((w.age&1)==0)rainbow(mc,w.pos,w.height,w.age/2);
            return ++w.age>=14;
        });
        boolean playing=mc.screen instanceof Panel;
        if(playing&&seat!=0&&mc.getConnection()!=null&&now>=nextPing){input(seat,Relay.PING);nextPing=now+1_000_000_000L;}
        guests.entrySet().removeIf(e->now-e.getValue().time>2_000_000_000L);
        if(!playing)listen(mc,now);
        else for(Guest e:guests.values())e.sounds.clear();
        if(mc.screen==null&&open.consumeClick()){
            Sfx.stop();heard=Long.MIN_VALUE;seat=0;
            machine=new Machine(System.nanoTime());machine.mount();machine.client(mc.player.getUUID());machine.audio=audio;audio.close();machine.allowAudio=true;
            machine.practice(100);show=new Dashboard();last=now;dirty=true;mc.setScreen(new Panel());
        }
    }
    private void listen(Minecraft mc,long now){
        double best=14;long owner=Long.MIN_VALUE;
        for(var en:guests.entrySet()){
            Guest e=en.getValue();double distance=e.point.distanceTo(mc.player.position());
            if(now-e.time<1_800_000_000L&&distance<best){best=distance;owner=en.getKey();}
        }
        if(owner!=heard){Sfx.stop();heard=owner;}
        for(var en:guests.entrySet())if(en.getKey()!=owner)en.getValue().sounds.clear();
        if(owner==Long.MIN_VALUE)return;
        Guest e=guests.get(owner);
        float volume=RelayState.volume(best)*mc.options.getSoundSourceVolume(SoundSource.MASTER)*mc.options.getSoundSourceVolume(SoundSource.BLOCKS);
        Sfx.nearby(volume*audio.ambient(),e.sounds);
    }
    private static final Surface[] translated={null,new Surface(),new Surface(),new Surface(),new Surface()};
    private static final class Surface{
        DynamicTexture texture;Identifier id;
        void clear(Minecraft mc){
            if(id!=null)mc.getTextureManager().release(id);
            texture=null;id=null;
        }
        void upload(java.awt.image.BufferedImage frame){
            int W=frame.getWidth(),H=frame.getHeight();
            if(texture==null||texture.getPixels()==null){
                texture=new DynamicTexture("Deep Vein",W,H,false);
                id=Identifier.fromNamespaceAndPath("deepvein","screen/"+UUID.randomUUID());
                Minecraft.getInstance().getTextureManager().register(id,texture);
            }
            int[] rgb=((DataBufferInt)frame.getRaster().getDataBuffer()).getData();
            NativeImage img=texture.getPixels();
            for(int y=0,k=0;y<H;y++)for(int x=0;x<W;x++,k++){
                int v=rgb[k];img.setPixelABGR(x,y,0xff000000|(v&255)<<16|v&0xff00|(v>>16&255));
            }
            texture.upload();
        }
    }
    boolean visible(Vec3 center,Vec3 eye,Direction facing){
        Vec3 delta=center.subtract(eye);
        return delta.lengthSqr()<=24*24&&delta.x*facing.getStepX()+delta.z*facing.getStepZ()<0;
    }
    private static void vertex(VertexConsumer v,Matrix4f matrix,float x,float y,float u,float w){
        v.addVertex(matrix,x,y,0).setColor(255,255,255,255).setUv(u,w)
             .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(0,1,0);
    }
    static void rainbow(Minecraft mc,BlockPos b,double dy,int j){
        int[] colors={0xff3263,0xff8130,0xffdf33,0x45ff9c,0x2cd9ff,0x8064ff,0xff72ed};
        int col=colors[j];
        var dust=new net.minecraft.core.particles.DustParticleOptions(
            col,1.32f);
        for(int k=0;k<9;k++){
            double a=(k*2+j*.31)*Math.PI/9,r=.28+.081*j;
            mc.level.addParticle(dust,b.getX()+.5+r*Math.cos(a),b.getY()+dy+.12+j*.155,
                b.getZ()+.5+r*Math.sin(a),.035*Math.cos(a),.035,.035*Math.sin(a));
        }
    }
    static final class Display extends BlockEntityRenderState {
        Direction facing;
        String hits,chain,gap;
        Identifier card;
    }
    static final class LED implements BlockEntityRenderer<Tables.Record,Display>{
        public Display createRenderState(){return new Display();}
        @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(Tables.Record r){
            // The renderer belongs to the base, but the digits sit two blocks above it.
            return new net.minecraft.world.phys.AABB(r.getBlockPos()).expandTowards(0,2,0);
        }
        public int getViewDistance(){return 24;}
        public void extractRenderState(Tables.Record r,Display d,float part,Vec3 eye,ModelFeatureRenderer.CrumblingOverlay overlay){
            BlockEntityRenderer.super.extractRenderState(r,d,part,eye,overlay);
            var pos=r.getBlockPos();
            d.facing=r.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
            d.hits=null;d.card=null;
            if(r.getLevel()!=null&&r.getBlockState().getValue(Tables.TALL)&&r.getLevel().getBlockState(pos.above(2)).is(Tables.COUNTER.get())){
                d.hits=Lang.get("title.wins")+Math.min(99999,r.visibleWins);
                d.chain=Lang.get("title.run")+Math.min(9999,r.visibleChain);
                d.gap=Lang.spins(Hall.display(r.visibleGap));
            }
            var console=DeepVein.Events.instance;
            if(Minecraft.getInstance().screen instanceof Panel)return;
            Guest closest=null;double distance=576;
            for(var g:console.guests.values()){
                if(g.state==Relay.AUDIO||!console.visible(g.point,eye,g.facing))continue;
                double sq=g.point.distanceToSqr(eye);
                if(sq<distance){distance=sq;closest=g;}
            }
            if(closest!=null&&closest==console.guests.get(pos.asLong()))d.card=(Lang.ja()||translated[closest.state].id==null?CARDS[closest.state]:translated[closest.state].id);
        }
        public void submit(Display d,PoseStack pose,SubmitNodeCollector out,CameraRenderState camera){
            pose.pushPose();
            pose.translate(.5,0,.5);
            pose.mulPose(Axis.YP.rotationDegrees(-d.facing.toYRot()));
            if(d.card!=null){
                pose.pushPose();pose.translate(0,CARD_Y,CARD_DEPTH);
                out.submitCustomGeometry(pose,RenderTypes.entityCutout(d.card),(p,v)->{
                    vertex(v,p.pose(),-.28625f,.175625f,0,0);vertex(v,p.pose(),-.28625f,-.175625f,0,1);
                    vertex(v,p.pose(),.28625f,-.175625f,1,1);vertex(v,p.pose(),.28625f,.175625f,1,0);
                });
                pose.popPose();
            }
            if(d.hits!=null){
                pose.translate(0,2.3125,.364);pose.scale(.008f,-.008f,.008f);
                text(out,pose,d.hits,CounterLayout.LEFT,-10,0xffffd158,CounterLayout.STATS_WIDTH,.92f);
                text(out,pose,d.chain,CounterLayout.LEFT,2,0xff65ffde,CounterLayout.STATS_WIDTH,.92f);
                text(out,pose,d.gap,CounterLayout.RIGHT,-4,0xff65ffde,CounterLayout.SPINS_WIDTH,1.25f);
            }
            pose.popPose();
        }
        private void text(SubmitNodeCollector out,PoseStack pose,String text,int x,int y,int color,int width,float limit){
            int size=Minecraft.getInstance().font.width(text);
            float scale=Math.min(limit,(float)width/Math.max(1,size));
            pose.pushPose();pose.translate(x,0,0);pose.scale(scale,scale,1);
            out.submitText(pose,-size/2f,y,Component.literal(text).getVisualOrderText(),false,net.minecraft.client.gui.Font.DisplayMode.NORMAL,0xf000f0,color,0,0);
            pose.popPose();
        }
    }
    private static final class Report extends Screen{
        final Surface surface=new Surface();final BusinessDays.Pages report;
        final MeterView meter=new MeterView();int painted=-1;
        int x,y,w,h;
        Report(BusinessDays.Pages value){super(Component.literal(Lang.get("cabinet.deep_vein_counter")));report=value;}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void extractRenderState(GuiGraphicsExtractor ctx,int mx,int my,float delta){
            if(surface.id==null||painted!=meter.page){
                surface.upload(meter.render(report,false,false));painted=meter.page;
            }
            double ratio=Math.min(width/1480.,height/920.);
            w=(int)(1440*ratio);h=(int)(880*ratio);x=(width-w)/2;y=(height-h)/2;
            ctx.fill(0,0,width,height,0xb5020612);
            ctx.blit(surface.id,x,y,x+w,y+h,0,1,0,1);
        }
        @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
            double mx=event.x(),my=event.y();int button=event.button();
            if(button!=0||w==0||h==0)return true;
            int px=(int)((mx-x)*1440/w),py=(int)((my-y)*880/h);
            if(px>=1184&&px<=1394&&py>=789&&py<=848)onClose();
            else meter.select(px,py);
            return true;
        }
        @Override public boolean keyPressed(KeyEvent event){int key=event.key();
            if(meter.key(key==GLFW.GLFW_KEY_LEFT?37:key==GLFW.GLFW_KEY_RIGHT?39:key))return true;
            return super.keyPressed(event);
        }
        @Override public void removed(){surface.clear(Minecraft.getInstance());}
    }
    private static final class Manager extends Screen {
        final long id;
        int stake,setting,unit;
        boolean confirm,reset,multi,migrated;String date;
        String token;
        net.minecraft.client.gui.components.Button settingButton,rateButton,removeButton,resetButton;
        Manager(Relay.Frame f){super(Component.literal(Lang.get("cabinet.deep_vein_manage_cabinet")));id=f.id();update(f);}
        @Override public boolean isPauseScreen(){return false;}
        void update(Relay.Frame f){
            multi=f.state()[98]==1;migrated=f.state()[99]==1;unit=f.state()[87];stake=f.state()[72];setting=f.state()[74];token=f.token();confirm=reset=false;date=java.time.LocalDate.ofEpochDay(f.state()[75]).toString();
            if(settingButton!=null)labels();
        }
        void labels(){
            settingButton.setMessage(Component.literal(Lang.get("cabinet.level")+setting+Lang.get("cabinet.base_1")+Rules.ODDS[setting-1]+"     ▶"));
            rateButton.active=stake>0;
            rateButton.setMessage(Component.literal(stake==0?Lang.get("cabinet.check_currency_settings"):
                (migrated?Lang.get("cabinet.6migrated"):Lang.get("cabinet.cost"))+(multi?"×"+stake+Lang.get("currency.chip_x1"):Lang.tokens(stake))+Lang.get("cabinet.spin")));
            resetButton.setMessage(Component.literal(reset?Lang.get("cabinet.cpress_again_to_clear_today"):Lang.get("cabinet.breset_today")+date));
            removeButton.setMessage(Component.literal(confirm?Lang.get("cabinet.cpress_again_to_confirm_removal"):Lang.get("cabinet.6remove_cabinet")));
        }
        net.minecraft.client.gui.components.Button button(int x,int y,int w,Runnable action){
            return addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.empty(),b->action.run()).bounds(x,y,w,20).build());
        }
        @Override protected void init(){
            int x=width/2-116,y=height/2-89;
            settingButton=button(x,y+43,232,()->input(id,Relay.NEW_SETTING));
            rateButton=button(x,y+68,232,()->input(id,Relay.NEW_RATE));
            resetButton=button(x,y+114,232,()->{
                if(reset){reset=false;labels();input(id,Relay.RESET_TODAY);}
                else{confirm=false;reset=true;labels();}
            });
            removeButton=button(x,y+142,152,()->{if(confirm)input(id,Relay.REMOVE);else{reset=false;confirm=true;labels();}});
            button(x+157,y+142,75,this::onClose).setMessage(Component.literal(Lang.get("cues.close")));
            labels();
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float t){
            int x=width/2,y=height/2-89;
            g.fill(x-126,y-2,x+126,y+176,0xff37637b);g.fill(x-125,y,x+125,y+175,0xfc0a1422);
            g.fill(x-125,y,x+125,y+2,0xff63f5dc);
            g.centeredText(font,title,x,y+10,0xffffd971);
            g.centeredText(font,font.plainSubstrByWidth(Lang.currency(token),226),x,y+26,0xff6fffd6);
            g.centeredText(font,unit+Lang.get("cabinet.balls_spin_3r")+450/unit+"    10R  ×"+1500/unit,x,y+96,0xffbfd2ed);
            super.extractRenderState(g,mx,my,t);
        }
        @Override public void removed(){if(Minecraft.getInstance().getConnection()!=null)input(id,Relay.LEAVE);}
    }
    private final class ShopScreen extends Screen {
        final Surface surface=new Surface();final PrizeView view;
        long nonce;int x,y,w,h;
        Relay.Catalog data;
        final Set<Integer> keys=new HashSet<>();
        String itemName(String id){
            var item=Exchange.resolve(id);
            return item==net.minecraft.world.item.Items.AIR?id:new net.minecraft.world.item.ItemStack(item).getHoverName().getString();
        }
        Prizes.State local(Prizes.State s){
            var items=s.offers().stream().map(o->new Prizes.Offer(itemName(o.id()),o.price(),o.count())).toList();
            return new Prizes.State(s.best(),s.claimed(),s.balance(),s.multi()?s.currency():itemName(s.currency()),items,s.enabled(),s.multi(),s.rewards());
        }
        ShopScreen(Relay.Catalog c){
            super(Component.literal(Lang.get("trade.star_vein_exchange")));data=c;nonce=c.nonce();
            view=new PrizeView(local(c.state()),false,this::onClose);
            view.submit=i->net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Relay.Order(nonce,i));
            view.ring=()->{
                var mc=Minecraft.getInstance();
                if(mc.player!=null&&audio.ambient()>0)
                    mc.player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,.62f*audio.ambient(),1.45f);
            };
        }
        void receive(Relay.Catalog c){
            if(!view.waiting||view.index!=c.index()||c.nonce()<=nonce)return;
            data=c;nonce=c.nonce();view.update(local(c.state()),c.index(),c.result());
        }
        @Override public boolean isPauseScreen(){return false;}
        @Override public void extractRenderState(GuiGraphicsExtractor ctx,int mx,int my,float delta){
            if(surface.id==null||view.dirty)surface.upload(view.render());
            double z=Math.min(width/1480.,height/920.);
            w=(int)(1440*z);h=(int)(880*z);x=(width-w)/2;y=(height-h)/2;
            ctx.fill(0,0,width,height,0xb5020612);ctx.blit(surface.id,x,y,x+w,y+h,0,1,0,1);
            if(w<=0||h<=0)return;
            int px=(mx-x)*1440/w,py=(my-y)*880/h;
            var items=data.state().offers();
            if(view.index<0){
                for(int j=0;j<3;j++){
                    int n=view.page*3+j;if(n>=items.size())break;
                    int left=50+j*455;
                    var stack=new net.minecraft.world.item.ItemStack(Exchange.resolve(items.get(n).id()));
                    ctx.pose().pushMatrix();ctx.pose().translate(x+(left+49)*w/1440f,y+663*h/880f);
                    float scale=3.7f*w/1440;ctx.pose().scale(scale,scale);
                    ctx.item(stack,-8,-8);ctx.pose().popMatrix();
                    if(px>=left&&px<left+430&&py>=616&&py<753)
                        ctx.setTooltipForNextFrame(font,Component.literal(items.get(n).id()),mx,my);
                }
            }else if(view.index>=3){
                var item=items.get(view.index-3);
                ctx.pose().pushMatrix();ctx.pose().translate(x+w*.5f,y+345*h/880f);
                float scale=8f*w/1440;ctx.pose().scale(scale,scale);
                ctx.item(new net.minecraft.world.item.ItemStack(Exchange.resolve(item.id())),-8,-8);
                ctx.pose().popMatrix();
            }
        }
        @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
            double mx=event.x(),my=event.y();int button=event.button();
            if(button==0&&w>0&&h>0)view.click((int)((mx-x)*1440/w),(int)((my-y)*880/h));
            return true;
        }
        @Override public boolean keyPressed(KeyEvent event){int key=event.key();
            if(!keys.add(key))return true;
            if(view.waiting&&key==GLFW.GLFW_KEY_ESCAPE){onClose();return true;}
            view.key(switch(key){
                case GLFW.GLFW_KEY_ESCAPE->27;case GLFW.GLFW_KEY_ENTER,GLFW.GLFW_KEY_KP_ENTER->10;
                case GLFW.GLFW_KEY_LEFT->37;case GLFW.GLFW_KEY_RIGHT->39;default->key;
            });return true;
        }
        @Override public boolean keyReleased(KeyEvent event){int key=event.key();keys.remove(key);return true;}
        @Override public void removed(){
            surface.clear(Minecraft.getInstance());
            if(Minecraft.getInstance().getConnection()!=null)net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Relay.Order(nonce,-1));
        }
    }
    private final class Panel extends Screen {
        private Fit fit=Fit.screen(320,240);
        private final Set<Integer> down=new HashSet<>();
        Panel(){super(Component.literal(Lang.get("board.deep_vein")));show.finish=this::onClose;}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void extractBackground(GuiGraphicsExtractor context,int x,int y,float delta){}
        @Override public void extractRenderState(GuiGraphicsExtractor ctx,int mx,int my,float delta){
            if(machine==null)return;
            if(!Minecraft.getInstance().isWindowActive()&&machine.auto){machine.release();dirty=true;}
            fit=Fit.screen(width,height);
            show.hover(fit.localX(mx),fit.localY(my));
            long now=System.nanoTime();
            if(dirty||seat==0&&now-paint>=33_000_000L){
                if(seat==0&&show.shop==null)machine.update(Math.min(150,(now-last)/1e6));
                machine.ambience();last=paint=now;dirty=false;
                local.upload(show.render(machine));
            }
            ctx.fill(0,0,width,height,0xff040910);
            int w=Dashboard.WIDTH,h=Dashboard.HEIGHT;
            ctx.blit(local.id,fit.x(),fit.y(),fit.x()+fit.w(),fit.y()+fit.h(),0,1,0,1);
        }
        @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
            double x=event.x(),y=event.y();int button=event.button();
            if(button!=0||machine==null)return false;
            show.move(machine,fit.localX(x),fit.localY(y));dirty=true;return true;
        }
        @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
            double x=event.x(),y=event.y();int button=event.button();
            if(machine!=null&&button==0&&fit.inside(x,y)){
                show.down(machine,fit.localX(x),fit.localY(y));dirty=true;return true;
            }return false;
        }
        @Override public boolean mouseScrolled(double x,double y,double horizontal,double delta){
            if(machine!=null&&fit.inside(x,y)&&machine.menu==0){if(show.notice==null&&show.slider<0&&show.shop==null)machine.command(delta>0?39:37);dirty=true;return true;}return false;
        }
        @Override public boolean mouseReleased(MouseButtonEvent event){
            double x=event.x(),y=event.y();int button=event.button();
            if(machine!=null&&button==0){show.up(machine,fit.localX(x),fit.localY(y));dirty=true;}return true;
        }
        @Override public boolean keyReleased(KeyEvent event){int key=event.key();
            down.remove(key);return true;
        }
        @Override public boolean keyPressed(KeyEvent event){int key=event.key();
            if(machine==null)return super.keyPressed(event);
            if(key!=GLFW.GLFW_KEY_LEFT&&key!=GLFW.GLFW_KEY_RIGHT&&!down.add(key))return true;
            int k=switch(key){
                case GLFW.GLFW_KEY_ESCAPE->27;case GLFW.GLFW_KEY_ENTER,GLFW.GLFW_KEY_KP_ENTER->10;
                case GLFW.GLFW_KEY_LEFT->37;case GLFW.GLFW_KEY_RIGHT->39;case GLFW.GLFW_KEY_UP->38;case GLFW.GLFW_KEY_DOWN->40;
                default->key;
            };
            show.key(machine,k);dirty=true;return true;
        }
        @Override public void removed(){
            if(machine!=null){
                if(seat!=0&&world==Minecraft.getInstance().level&&Minecraft.getInstance().getConnection()!=null)input(seat,Relay.LEAVE);
                machine.remote=null;seat=0;
                machine.release();machine.auto=false;machine.menu=0;
                show.endDrag();audio.close();show.cabinet.zoom=false;show.hover(-1,-1);dirty=true;

            }
            Sfx.stop();for(var e:guests.values())e.sounds.clear();
        }
    }
}
