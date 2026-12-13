package com.foam.relict.expansion;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import net.minecraft.core.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.*;
import net.minecraft.core.registries.Registries;

/** Independent lava with native lava simulation, not a global texture override. */
public final class ClassicFluids {
    private ClassicFluids() {}
    public static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES,RelictMod.MODID);
    public static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(Registries.FLUID,RelictMod.MODID);
    public static final DeferredHolder<FluidType,FluidType> TYPE=TYPES.register("classic_lava",()->new FluidType(FluidType.Properties.create()
            .descriptionId("block.relict.classic_lava").canSwim(false).canDrown(false).pathType(PathType.LAVA).adjacentPathType(null)
            .sound(SoundActions.BUCKET_FILL,SoundEvents.BUCKET_FILL_LAVA).sound(SoundActions.BUCKET_EMPTY,SoundEvents.BUCKET_EMPTY_LAVA)
            .lightLevel(15).density(3000).viscosity(6000).temperature(1300)) {
        @Override public double motionScale(Entity e){return e.level().dimensionType().ultraWarm()?.007:.0023333333333333335;}
        @Override public boolean move(FluidState s,LivingEntity e,Vec3 input,double gravity){
            double y=e.getY();e.moveRelative(.02F,input);e.move(MoverType.SELF,e.getDeltaMovement());
            e.setDeltaMovement(e.getDeltaMovement().scale(.5).add(0,e.isNoGravity()?0:-gravity/4,0));
            Vec3 v=e.getDeltaMovement();if(e.horizontalCollision&&e.isFree(v.x,v.y+.6-e.getY()+y,v.z))e.setDeltaMovement(v.x,.3,v.z);
            return true;
        }
        @Override public void setItemMovement(ItemEntity e){Vec3 v=e.getDeltaMovement();e.setDeltaMovement(v.x*.95,v.y+(v.y<.06?.0005:0),v.z*.95);}
        @Override public boolean canConvertToSource(FluidState state,LevelReader level,BlockPos pos){return level instanceof Level l&&l.getGameRules().getBoolean(GameRules.RULE_LAVA_SOURCE_CONVERSION);}
    });
    public static final DeferredHolder<Fluid,OldLava> STILL=FLUIDS.register("classic_lava",Source::new);
    public static final DeferredHolder<Fluid,OldLava> FLOWING=FLUIDS.register("flowing_classic_lava",Flowing::new);
    public static final DeferredBlock<OldLavaBlock> BLOCK=ClassicExpansion.BLOCKS.registerBlock("classic_lava",OldLavaBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.LAVA));
    public static final DeferredItem<BucketItem> BUCKET=ClassicExpansion.ITEMS.register("classic_lava_bucket",()->new BucketItem(STILL.get(),new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static void register(IEventBus bus){TYPES.register(bus);FLUIDS.register(bus);}

    public abstract static class OldLava extends LavaFluid {
        @Override public FluidType getFluidType(){return TYPE.get();}
        @Override public Fluid getFlowing(){return FLOWING.get();}
        @Override public Fluid getSource(){return STILL.get();}
        @Override public Item getBucket(){return BUCKET.get();}
        @Override public boolean isSame(Fluid other){return other==STILL.get()||other==FLOWING.get();}
        @Override public BlockState createLegacyBlock(FluidState state){return BLOCK.get().defaultBlockState().setValue(LiquidBlock.LEVEL,getLegacyLevel(state));}
        @Override protected void spreadTo(LevelAccessor level,BlockPos pos,BlockState block,Direction direction,FluidState state){
            if(direction==Direction.DOWN&&level.getFluidState(pos).is(FluidTags.WATER)){
                if(block.getBlock() instanceof LiquidBlock)level.setBlock(pos,ModBlocks.STONE.get().defaultBlockState(),3);
                level.levelEvent(1501,pos,0);return;
            }
            super.spreadTo(level,pos,block,direction,state);
        }
    }
    public static final class Source extends OldLava {
        @Override public int getAmount(FluidState state){return 8;}
        @Override public boolean isSource(FluidState state){return true;}
    }
    public static final class Flowing extends OldLava {
        @Override protected void createFluidStateDefinition(StateDefinition.Builder<Fluid,FluidState> b){super.createFluidStateDefinition(b);b.add(LEVEL);}
        @Override public int getAmount(FluidState state){return state.getValue(LEVEL);}
        @Override public boolean isSource(FluidState state){return false;}
    }
    public static final class OldLavaBlock extends LiquidBlock {
        public OldLavaBlock(BlockBehaviour.Properties p){super(STILL.get(),p);}
        public static BlockState cooledState(FluidState state){return state.isSource()?ClassicExpansion.OBSIDIAN.get().defaultBlockState():ModBlocks.COBBLESTONE.get().defaultBlockState();}
        private boolean cool(Level level,BlockPos pos){
            for(Direction d:Direction.values())if(d!=Direction.DOWN&&level.getFluidState(pos.relative(d)).is(FluidTags.WATER)){
                level.setBlockAndUpdate(pos,cooledState(level.getFluidState(pos)));level.levelEvent(1501,pos,0);return true;
            }
            return false;
        }
        @Override protected void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moving){if(!cool(l,p))l.scheduleTick(p,s.getFluidState().getType(),STILL.get().getTickDelay(l));}
        @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block b,BlockPos from,boolean moving){if(!cool(l,p))l.scheduleTick(p,s.getFluidState().getType(),STILL.get().getTickDelay(l));}
        @Override protected void entityInside(BlockState s,Level l,BlockPos p,Entity e){
            // NeoForge's isInLava() recognizes only its vanilla type; independent
            // types need their own damage entry point, bounded by actual depth.
            if(!l.isClientSide&&e.getBoundingBox().minY<p.getY()+s.getFluidState().getHeight(l,p))e.lavaHurt();
        }
    }
}
