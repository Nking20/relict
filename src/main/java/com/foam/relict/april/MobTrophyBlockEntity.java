package com.foam.relict.april;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class MobTrophyBlockEntity extends BlockEntity {
    private MobTrophy.Data data;
    private Component customName;
    private boolean loadedTrophyTag;
    private long lastSound = Long.MIN_VALUE;

    public MobTrophyBlockEntity(BlockPos pos, BlockState state) {
        super(AprilContent.TROPHY_ENTITY.get(), pos, state);
    }

    public MobTrophy.Data data() { return data; }

    ItemStack displayStack() {
        var stack = data == null ? new ItemStack(AprilContent.TROPHY_ITEM.get()) : MobTrophy.stack(data);
        if (customName != null) stack.set(DataComponents.CUSTOM_NAME, customName);
        return stack;
    }

    void toggleBase() {
        if (!(level instanceof ServerLevel) || data == null) return;
        data = new MobTrophy.Data(data.subject(), data.grade(), data.shiny(), !data.showBase());
        setChanged();
        updateDisplay();
    }

    void updateDisplay() {
        if (!(level instanceof ServerLevel)) return;
        var state = level.getBlockState(worldPosition);
        if (!state.is(AprilContent.TROPHY.get())) return;
        var updated = MobTrophyBlock.displayState(state, data);
        if (state != updated) level.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
        else level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        scheduleDisplayRepair();
    }

    private void scheduleDisplayRepair() {
        if (loadedTrophyTag && level instanceof ServerLevel && getBlockState().is(AprilContent.TROPHY.get())
                && getBlockState() != MobTrophyBlock.displayState(getBlockState(), data)) {
            // A structure or migrated block entity can supply its data after the block state.
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadedTrophyTag = true;
        data = tag.contains("Trophy") ? MobTrophy.retainSubject(
                MobTrophy.Data.CODEC.parse(NbtOps.INSTANCE, tag.get("Trophy")).result().orElse(null)) : null;
        customName = tag.contains("TrophyName") ? ComponentSerialization.CODEC.parse(
                registries.createSerializationContext(NbtOps.INSTANCE), tag.get("TrophyName")).result().orElse(null) : null;
        scheduleDisplayRepair();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (data != null) MobTrophy.Data.CODEC.encodeStart(NbtOps.INSTANCE, data).result()
                .ifPresent(value -> tag.put("Trophy", value));
        if (customName != null) ComponentSerialization.CODEC.encodeStart(
                registries.createSerializationContext(NbtOps.INSTANCE), customName).result()
                .ifPresent(value -> tag.put("TrophyName", value));
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        data = MobTrophy.retainSubject(components.get(AprilContent.TROPHY_DATA.get()));
        customName = components.get(DataComponents.CUSTOM_NAME);
        setChanged();
        updateDisplay();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (data != null) components.set(AprilContent.TROPHY_DATA.get(), data);
        if (customName != null) components.set(DataComponents.CUSTOM_NAME, customName);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void playSound() {
        if (data == null || level == null || level.getGameTime() < lastSound + 20) return;
        var subject = data.subject();
        SoundEvent sound = switch (subject.getNamespace()) {
            case "minecraft" -> vanillaSound(subject.getPath());
            case "relict" -> relictSound(subject.getPath());
            default -> null;
        };
        if (sound != null) {
            lastSound = level.getGameTime();
            level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.7F, 1.0F);
        }
    }

    private static SoundEvent vanillaSound(String path) {
        // Some vanilla mobs share sounds or use a sound event other than their own ambient key.
        return switch (path) {
            case "allay" -> SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
            case "axolotl" -> SoundEvents.AXOLOTL_IDLE_AIR;
            case "bee" -> SoundEvents.BEE_LOOP;
            case "breeze" -> SoundEvents.BREEZE_IDLE_GROUND;
            case "cave_spider" -> SoundEvents.SPIDER_AMBIENT;
            case "creeper" -> SoundEvents.CREEPER_PRIMED;
            case "giant" -> SoundEvents.ZOMBIE_AMBIENT;
            case "iron_golem" -> SoundEvents.IRON_GOLEM_STEP;
            case "magma_cube" -> SoundEvents.MAGMA_CUBE_SQUISH;
            case "mooshroom" -> SoundEvents.COW_AMBIENT;
            case "pufferfish" -> SoundEvents.PUFFER_FISH_AMBIENT;
            case "slime" -> SoundEvents.SLIME_SQUISH;
            case "sniffer" -> SoundEvents.SNIFFER_IDLE;
            case "tadpole" -> SoundEvents.TADPOLE_FLOP;
            case "trader_llama" -> SoundEvents.LLAMA_AMBIENT;
            case "turtle" -> SoundEvents.TURTLE_AMBIENT_LAND;
            default -> BuiltInRegistries.SOUND_EVENT.getOptional(
                    ResourceLocation.withDefaultNamespace("entity." + path + ".ambient")).orElse(null);
        };
    }

    private static SoundEvent relictSound(String path) {
        return switch (path) {
            case "old_zombie", "giant" -> SoundEvents.ZOMBIE_AMBIENT;
            case "mega_spud" -> com.foam.relict.potato.PotatoAdventure.SPUD_IDLE.get();
            case "old_skeleton" -> SoundEvents.SKELETON_AMBIENT;
            case "old_cow" -> com.foam.relict.restoration.BetaContent.COW_AMBIENT.get();
            case "moobloom" -> SoundEvents.COW_AMBIENT;
            case "old_squid" -> SoundEvents.SQUID_AMBIENT;
            case "human", "human_npc", "low_head_steve" -> SoundEvents.PLAYER_HURT;
            case "mine_sprite" -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case "notch" -> SoundEvents.PLAYER_LEVELUP;
            case "batato" -> SoundEvents.BAT_AMBIENT;
            case "poisonous_potato_zombie" -> SoundEvents.HUSK_AMBIENT;
            case "toxifin" -> com.foam.relict.potato.PotatoAdventure.TOXIFIN_IDLE.get();
            case "plaguewhale" -> com.foam.relict.potato.PotatoAdventure.WHALE_IDLE.get();
            case "old_pig", "living_pigman" -> SoundEvents.PIG_AMBIENT;
            case "old_zombie_pigman" -> SoundEvents.ZOMBIFIED_PIGLIN_AMBIENT;
            case "old_chicken", "diamond_chicken" -> SoundEvents.CHICKEN_AMBIENT;
            case "old_sheep" -> SoundEvents.SHEEP_AMBIENT;
            case "classic_spider", "classic_cave_spider" -> com.foam.relict.restoration.BetaContent.SPIDER_AMBIENT.get();
            case "classic_wolf" -> SoundEvents.WOLF_AMBIENT;
            case "pink_wither" -> SoundEvents.WITHER_AMBIENT;
            case "love_golem" -> SoundEvents.IRON_GOLEM_STEP;
            case "iceologer" -> SoundEvents.EVOKER_AMBIENT;
            case "red_dragon" -> SoundEvents.ENDER_DRAGON_AMBIENT;
            case "wildfire" -> SoundEvents.BLAZE_AMBIENT;
            default -> null;
        };
    }
}
