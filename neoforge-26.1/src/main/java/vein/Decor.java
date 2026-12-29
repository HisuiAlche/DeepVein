package vein;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

final class Decor extends Block {
    static final List<java.util.function.Supplier<Item>> items=new ArrayList<>();
    static java.util.function.Supplier<Decor> add(String name,int kind){
        var reg=Tables.BLOCKS.register(name,()->new Decor(name,kind));
        items.add(Tables.ITEMS.register(name,()->new BlockItem(reg.get(),Tables.item(name).stacksTo(16))));
        return reg;
    }
    static final java.util.function.Supplier<Decor> SHOP=add("exchange",3);
    static void init(){
        for(int i=0;i<3;i++)add(Prizes.ID[i].substring("deepvein:".length()),i);
    }
    final int kind;
    final VoxelShape[] shapes=new VoxelShape[4];
    Decor(String name,int k){
        super(Tables.block(name).strength(k==3?2f:.6f).sound(k==1?SoundType.WOOL:k==0?SoundType.WOOD:SoundType.METAL)
              .noOcclusion().lightLevel(s->k==3?8:k==2?4:0));
        kind=k;
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH));
        for(Direction f:Direction.Plane.HORIZONTAL){
            double x=8-7.25*f.getStepX(),z=8-7.25*f.getStepZ();
            double w=f.getStepX()==0?6:.75,d=f.getStepX()==0?.75:6;
            shapes[f.get2DDataValue()]=switch(k){
                case 0->box(x-w,0,z-d,x+w,16,z+d);
                case 1->box(1,0,1,15,15,15);
                case 2->box(3,0,3,13,15,13);
                default->box(.5,0,.5,15.5,16,15.5);
            };
        }
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(HORIZONTAL_FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        Direction f=kind==0?c.getClickedFace():c.getHorizontalDirection().getOpposite();
        if(!f.getAxis().isHorizontal())return null;
        var s=defaultBlockState().setValue(HORIZONTAL_FACING,f);
        return canSurvive(s,c.getLevel(),c.getClickedPos())?s:null;
    }
    @Override public boolean canSurvive(BlockState s,LevelReader l,BlockPos b){
        if(kind!=0)return true;
        var f=s.getValue(HORIZONTAL_FACING);var at=b.relative(f.getOpposite());
        return l.getBlockState(at).isFaceSturdy(l,at,f);
    }
    @Override public BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos b,Direction side,BlockPos adj,BlockState other,net.minecraft.util.RandomSource random){
        return canSurvive(s,l,b)?s:Blocks.AIR.defaultBlockState();
    }
    @Override public VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext c){
        return shapes[s.getValue(HORIZONTAL_FACING).get2DDataValue()];
    }
    @Override public InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult ray){
            var hand=InteractionHand.MAIN_HAND;
        if(kind!=3||hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(p instanceof ServerPlayer sp)Exchange.enter(sp,pos);
        return InteractionResult.SUCCESS;
    }
}
