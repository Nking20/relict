package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.expansion.ClassicFluids;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.carver.CanyonCarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CanyonWorldCarver;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.CaveCarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CaveWorldCarver;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.apache.commons.lang3.mutable.MutableBoolean;

/** Explicit dry carving, independent of the aquifer's near-surface sea-level shortcuts. */
@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class OldWorldCarvers {
    private static final Aquifer DRY_AQUIFER = new Aquifer() {
        @Override
        public BlockState computeSubstance(DensityFunction.FunctionContext context, double density) {
            return density > 0 ? null : Blocks.CAVE_AIR.defaultBlockState();
        }

        @Override
        public boolean shouldScheduleFluidUpdate() {
            return false;
        }
    };

    private OldWorldCarvers() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.CARVER, ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_dry_cave"), DryCave::new);
        event.register(Registries.CARVER, ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_dry_canyon"), DryCanyon::new);
    }

    private static boolean touchesWater(ChunkAccess chunk, BlockPos pos, Aquifer original) {
        if (!chunk.getBlockState(pos).getFluidState().isEmpty()) {
            return true;
        }
        BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();
        for (Direction direction : Direction.values()) {
            neighbor.setWithOffset(pos, direction);
            if ((neighbor.getX() >> 4) == chunk.getPos().x && (neighbor.getZ() >> 4) == chunk.getPos().z) {
                if (chunk.getBlockState(neighbor).getFluidState().is(FluidTags.WATER)) {
                    return true;
                }
            } else {
                // ChunkAccess cannot read its neighbors: never wrap coordinates into this chunk.
                // Conservatively keep a seal where the original aquifer expects water across a seam.
                BlockState boundary = original.computeSubstance(new DensityFunction.SinglePointContext(
                        neighbor.getX(), neighbor.getY(), neighbor.getZ()), 0);
                if (boundary != null && boundary.getFluidState().is(FluidTags.WATER)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static final class DryCave extends CaveWorldCarver {
        public DryCave() {
            super(CaveCarverConfiguration.CODEC);
        }

        @Override
        protected boolean carveBlock(CarvingContext context, CaveCarverConfiguration config, ChunkAccess chunk,
                                     Function<BlockPos, Holder<Biome>> biomes, CarvingMask mask,
                                     BlockPos.MutableBlockPos pos, BlockPos.MutableBlockPos checkPos,
                                     Aquifer aquifer, MutableBoolean reachedSurface) {
            if(touchesWater(chunk,pos,aquifer))return false;
            boolean carved=super.carveBlock(context,config,chunk,biomes,mask,pos,checkPos,DRY_AQUIFER,reachedSurface);
            if(carved&&chunk.getBlockState(pos).is(Blocks.LAVA))chunk.setBlockState(pos,ClassicFluids.BLOCK.get().defaultBlockState(),false);
            return carved;
        }
    }

    public static final class DryCanyon extends CanyonWorldCarver {
        public DryCanyon() {
            super(CanyonCarverConfiguration.CODEC);
        }

        @Override
        protected boolean carveBlock(CarvingContext context, CanyonCarverConfiguration config, ChunkAccess chunk,
                                     Function<BlockPos, Holder<Biome>> biomes, CarvingMask mask,
                                     BlockPos.MutableBlockPos pos, BlockPos.MutableBlockPos checkPos,
                                     Aquifer aquifer, MutableBoolean reachedSurface) {
            if(touchesWater(chunk,pos,aquifer))return false;
            boolean carved=super.carveBlock(context,config,chunk,biomes,mask,pos,checkPos,DRY_AQUIFER,reachedSurface);
            if(carved&&chunk.getBlockState(pos).is(Blocks.LAVA))chunk.setBlockState(pos,ClassicFluids.BLOCK.get().defaultBlockState(),false);
            return carved;
        }
    }
}
