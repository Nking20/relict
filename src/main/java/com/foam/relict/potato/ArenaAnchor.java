package com.foam.relict.potato;

import com.foam.relict.world.OldWorldKeys;
import com.mojang.serialization.MapCodec;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public final class ArenaAnchor extends BaseEntityBlock {
    private static final MapCodec<ArenaAnchor> CODEC = simpleCodec(ArenaAnchor::new);

    public ArenaAnchor(Properties properties) { super(properties); }
    @Override protected MapCodec<ArenaAnchor> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new State(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, PotatoAdventure.ANCHOR.get(), State::tick);
    }

    public static final class State extends BlockEntity {
        private boolean populated;
        private boolean defeated;
        private UUID boss;

        public State(BlockPos pos, BlockState state) { super(PotatoAdventure.ANCHOR.get(), pos, state); }

        private static void tick(Level level, BlockPos pos, BlockState state, State anchor) {
            if (!(level instanceof ServerLevel server) || !level.dimension().equals(OldWorldKeys.OLD_WORLD)
                    || anchor.populated || (level.getGameTime() + pos.asLong()) % 20 != 0
                    || !level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 28)) return;
            if (state.is(PotatoAdventure.ARENA_MARKER.get())) {
                if (server.getDifficulty() == Difficulty.PEACEFUL || !PotatoAdventure.ENABLED.get()) return;
                var spud = PotatoAdventure.MEGA_SPUD.get().create(server);
                if (spud == null) return;
                spud.bindArena(pos);
                if (!spawn(server, spud, pos)) return;
                anchor.boss = spud.getUUID();
            } else if (state.is(PotatoAdventure.VILLAGE_MARKER.get())) {
                for (int i = 0; i < 4; i++) {
                    var villager = EntityType.VILLAGER.create(server);
                    if (villager != null) {
                        PotatoAppearance.mark(villager);
                        spawn(server, villager, pos.offset(i * 2 - 5, 0, 0));
                    }
                }
            } else {
                var bat = PotatoAdventure.BATATO.get().create(server);
                if (bat != null) spawn(server, bat, pos.above(2));
                if (server.getDifficulty() != Difficulty.PEACEFUL) {
                    for (int i = 0; i < 3; i++) {
                        var zombie = PotatoAdventure.ZOMBIE.get().create(server);
                        if (zombie != null) spawn(server, zombie, pos.offset(0, 0, -i));
                    }
                }
            }
            anchor.populated = true;
            anchor.setChanged();
        }

        private static boolean spawn(ServerLevel level, Mob mob, BlockPos pos) {
            if (!level.hasChunkAt(pos)) return false;
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
            mob.setPersistenceRequired();
            return level.noCollision(mob) && level.addFreshEntity(mob);
        }

        boolean finish(UUID id) {
            if (defeated || !id.equals(boss)) return false;
            defeated = true;
            setChanged();
            return true;
        }

        boolean defeated(UUID id) {
            return defeated && id.equals(boss);
        }

        @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putBoolean("Populated", populated);
            tag.putBoolean("Defeated", defeated);
            if (boss != null) tag.putUUID("Boss", boss);
        }

        @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            populated = tag.getBoolean("Populated");
            defeated = tag.getBoolean("Defeated");
            boss = tag.hasUUID("Boss") ? tag.getUUID("Boss") : null;
        }
    }
}
