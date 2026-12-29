package vein;
import java.util.*;
import java.util.function.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

final class Relay {
    static final SimpleChannel bus=NetworkRegistry.newSimpleChannel(
        new ResourceLocation("deepvein","cabinet"),()->"18","18"::equals,"18"::equals);
    static final int GUEST=0,OPEN=1,FRAME=2,MANAGE=3,CLOSE=4;
    static final int LEAVE=Wire.LEAVE,STOP_FIRE=Wire.STOP_FIRE,ASK=Wire.ASK,RESUME=Wire.RESUME,PUSH_ONLY=Wire.PUSH_ONLY,POWER=Wire.POWER,PING=Wire.PING,NEW_SETTING=Wire.NEW_SETTING,NEW_RATE=Wire.NEW_RATE,REMOVE=Wire.REMOVE;
    record Input(long id,int key){
        void encode(FriendlyByteBuf b){b.writeLong(id);b.writeInt(key);}
        static Input decode(FriendlyByteBuf b){return new Input(b.readLong(),b.readInt());}
    }
    record Frame(int kind,long id,long pos,int face,String token,int[] state,byte[] packed){
        // Immutable snapshots. All recipients share one serialization.
        Frame(int kind,long id,long pos,int face,String token,int[] state){
            this(kind,id,pos,face,token,state,Packed.encode(state));
        }
        void encode(FriendlyByteBuf b){
            b.writeInt(kind);b.writeLong(id);b.writeLong(pos);b.writeInt(face);b.writeUtf(token,512);
            b.writeBytes(packed);
        }
        static Frame decode(FriendlyByteBuf b){
            int kind=b.readInt();long id=b.readLong(),pos=b.readLong();int face=b.readInt();String token=b.readUtf(512);
            int length=b.readableBytes();
            if(length>Packed.MAX)throw new IllegalArgumentException("frame size");
            byte[] bytes=new byte[length];b.readBytes(bytes);
            int[] a=Packed.decode(bytes);
            return new Frame(kind,id,pos,face,token,a,bytes);
        }
    }
    record Room(long pos,int flags,int effects){
        void encode(FriendlyByteBuf b){b.writeLong(pos);b.writeByte(flags);b.writeInt(effects);}
        static Room decode(FriendlyByteBuf b){return new Room(b.readLong(),b.readUnsignedByte(),b.readInt());}
    }
    record ReportData(BusinessDays.Pages pages){
        void encode(FriendlyByteBuf b){
            b.writeLong(pages.date());b.writeUtf(pages.caption(),128);
            for(int i=0;i<4;i++)b.writeByteArray(Packed.encode(pages.rows()[i].snapshot()));
        }
        static ReportData decode(FriendlyByteBuf b){
            long day=b.readLong();String caption=b.readUtf(128);
            Hall[] rows=new Hall[4];
            for(int i=0;i<4;i++){
                rows[i]=Hall.decode(Packed.decode(b.readByteArray(Packed.MAX)),false,i<3);
                if(rows[i]==null)throw new IllegalArgumentException("invalid report");
            }
            return new ReportData(new BusinessDays.Pages(day,caption,rows));
        }
    }
    static volatile Consumer<ReportData> report=n->{};
    static final int RESET_TODAY=104;
    static final int FIREWORK=128,AUDIO=5;
    static volatile Consumer<Room> ambient=n->{};
    static void send(ServerPlayer p,Room msg){bus.send(PacketDistributor.PLAYER.with(()->p),msg);}
    static volatile Consumer<Frame> receive=n->{};
    static void send(ServerPlayer p,Frame frame){bus.send(PacketDistributor.PLAYER.with(()->p),frame);}
    record Order(long nonce,int index){
        void encode(FriendlyByteBuf b){b.writeLong(nonce);b.writeInt(index);}
        static Order decode(FriendlyByteBuf b){return new Order(b.readLong(),b.readInt());}
    }
    record Catalog(long nonce,int index,int result,Prizes.State state){
        void encode(FriendlyByteBuf b){
            b.writeLong(nonce);b.writeInt(index);b.writeByte(result);b.writeInt(state.best());b.writeByte(state.claimed());
            b.writeLong(state.balance());b.writeBoolean(state.multi());b.writeBoolean(state.rewards());b.writeUtf(state.currency(),512);b.writeBoolean(state.enabled());
            b.writeByte(state.offers().size());
            for(var o:state.offers()){b.writeUtf(o.id(),256);b.writeInt(o.price());b.writeByte(o.count());}
        }
        static Catalog decode(FriendlyByteBuf b){
            long id=b.readLong();int index=b.readInt(),result=b.readUnsignedByte(),best=b.readInt(),mask=b.readUnsignedByte();
            long balance=b.readLong();boolean multi=b.readBoolean(),rewards=b.readBoolean();String token=b.readUtf(512);boolean enabled=b.readBoolean();
            int n=b.readUnsignedByte();if(n>Prizes.LIMIT)throw new IllegalArgumentException("offers");
            var offers=new ArrayList<Prizes.Offer>();
            for(int i=0;i<n;i++)offers.add(new Prizes.Offer(b.readUtf(256),b.readInt(),b.readUnsignedByte()));
            return new Catalog(id,index,result,new Prizes.State(best,mask,balance,token,List.copyOf(offers),enabled,multi,rewards));
        }
    }
    static volatile Consumer<Catalog> shop=n->{};
    static void init(){
        bus.registerMessage(4,Order.class,Order::encode,Order::decode,(o,s)->{
            var ctx=s.get();var p=ctx.getSender();if(p!=null)ctx.enqueueWork(()->Exchange.input(p,o));
            ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        bus.registerMessage(5,Catalog.class,Catalog::encode,Catalog::decode,(o,s)->{
            var ctx=s.get();ctx.enqueueWork(()->shop.accept(o));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        bus.registerMessage(3,ReportData.class,ReportData::encode,ReportData::decode,(n,s)->{
            var ctx=s.get();ctx.enqueueWork(()->report.accept(n));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        bus.registerMessage(2,Room.class,Room::encode,Room::decode,(msg,src)->{
            var ctx=src.get();ctx.enqueueWork(()->ambient.accept(msg));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        bus.registerMessage(0,Input.class,Input::encode,Input::decode,(msg,src)->{
            var ctx=src.get();ServerPlayer player=ctx.getSender();
            if(player!=null)ctx.enqueueWork(()->House.input(player,msg));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        bus.registerMessage(1,Frame.class,Frame::encode,Frame::decode,(n,s)->{
            var ctx=s.get();ctx.enqueueWork(()->receive.accept(n));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
