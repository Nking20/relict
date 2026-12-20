package com.foam.relict.historical;

import com.foam.relict.ecology.EcologyContent;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.item.Nostalgia;

import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

public final class RelictWanderer extends HistoricalMobs.Human implements Merchant {
    public static final int SKIN_COUNT = 3;
    static final int RESTOCK_TICKS = 4800;
    private static final int MIN_OFFERS = 7;
    public static final TagKey<Item> SOUVENIRS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("relict", "wanderer_souvenirs"));

    @Nullable private Player customer;
    @Nullable private MerchantOffers offers;
    private long nextRestock;

    public RelictWanderer(EntityType<? extends RelictWanderer> type, Level level) {
        super(type, level);
        if (!level.isClientSide) setAppearance(random.nextInt(SKIN_COUNT));
    }

    @Override
    public void settle(BlockPos at, boolean resident, RandomSource random) {
        super.settle(at, false, random);
        setAppearance(random.nextInt(SKIN_COUNT));
    }

    @Override
    protected boolean staysNearHome() { return false; }

    @Override
    public InteractionResult beginBarter(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !canTrade() || customer != null) return InteractionResult.PASS;
        if (!level().isClientSide) {
            restockIfDue(level().getGameTime());
            setTradingPlayer(player);
            getNavigation().stop();
            openTradingScreen(player, getDisplayName(), 1);
            if (!(player.containerMenu instanceof MerchantMenu)) setTradingPlayer(null);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (customer != null) {
            if (!canTrade() || !customer.isAlive() || customer.level() != level()
                    || customer.distanceToSqr(this) > 64 || !(customer.containerMenu instanceof MerchantMenu)) {
                setTradingPlayer(null);
            } else {
                getNavigation().stop();
                getLookControl().setLookAt(customer);
            }
        } else {
            restockIfDue(level().getGameTime());
        }
    }

    void restockIfDue(long gameTime) {
        if (nextRestock > 0 && gameTime >= nextRestock) {
            getOffers().forEach(MerchantOffer::resetUses);
            nextRestock = 0;
        }
    }

    @Override public void setTradingPlayer(@Nullable Player player) { customer = player; }
    @Override @Nullable public Player getTradingPlayer() { return customer; }

    @Override
    public MerchantOffers getOffers() {
        if (offers == null) offers = isClientSide() ? new MerchantOffers() : createOffers();
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) { this.offers = offers; }

    private MerchantOffers createOffers() {
        var range = RandomSource.create(getUUID().getMostSignificantBits() ^ getUUID().getLeastSignificantBits());
        var list = new MerchantOffers();
        int oreCount = 2 + range.nextInt(2);
        int materialCount = 2 + range.nextInt(2);
        var relics = new ArrayList<>(TechnicalRelics.rewardPool());
        while (list.size() < 3) {
            list.add(sale(2 + range.nextInt(3), new ItemStack(relics.remove(range.nextInt(relics.size()))), 3));
        }
        var nostalgia = registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(Nostalgia.KEY);
        if (nostalgia.isPresent() && range.nextInt(5) == 0) {
            int level = 1 + range.nextInt(2);
            list.add(sale(level == 1 ? 6 : 10,
                    EnchantedBookItem.createForEnchantment(new EnchantmentInstance(nostalgia.get(), level)), 2));
            materialCount--;
        }
        var ores = new ArrayList<>(List.of(ModBlocks.COAL_ORE.get(), ModBlocks.IRON_ORE.get(),
                ModBlocks.LAPIS_ORE.get(), ModBlocks.REDSTONE_ORE.get()));
        for (int i = 0; i < oreCount; i++) {
            var ore = ores.remove(range.nextInt(ores.size()));
            int amount = ore == ModBlocks.COAL_ORE.get() ? 4 : ore == ModBlocks.IRON_ORE.get() ? 3 : 2;
            list.add(sale(1, new ItemStack(ore, amount), 4));
        }
        // One travel supply even when a book takes another material slot.
        list.add(sale(2, new ItemStack(range.nextInt(3) == 0 ? EcologyContent.DUST.get() : ModItems.PHOTOGRAPH_FRAGMENT.get()), 4));
        var materials = new ArrayList<>(List.of(ModItems.ANCESTRAL_COAL.get(), HistoricalContent.OLD_QUARTZ.get(),
                ModItems.IRON_INGOT.get()));
        for (int i = 1; i < materialCount; i++) {
            var item = materials.remove(range.nextInt(materials.size()));
            int amount = item == ModItems.ANCESTRAL_COAL.get() ? 6 : 2 + range.nextInt(3);
            list.add(sale(1, new ItemStack(item, amount), 4));
        }
        var models = new ArrayList<>(BuiltInRegistries.ITEM.getTag(SOUVENIRS).stream()
                .flatMap(HolderSet::stream)
                .map(holder -> holder.value())
                .sorted(java.util.Comparator.comparing(BuiltInRegistries.ITEM::getKey)).toList());
        int modelCount = models.isEmpty() ? 0 : 1 + range.nextInt(Math.min(3, models.size()));
        while (modelCount-- > 0) {
            var model = models.remove(range.nextInt(models.size()));
            list.add(sale(32 + range.nextInt(17), new ItemStack(model), 1));
        }
        return list;
    }

    private void expandSavedOffers(MerchantOffers saved) {
        if (saved.size() >= MIN_OFFERS) return;
        boolean hasSouvenir = saved.stream().anyMatch(offer -> isModel(offer.getResult()));
        for (var candidate : createOffers()) {
            if (hasSouvenir && isModel(candidate.getResult())) continue;
            if (saved.stream().noneMatch(offer -> offer.getResult().is(candidate.getResult().getItem()))) saved.add(candidate);
        }
    }

    private static boolean isModel(ItemStack stack) {
        return stack.is(SOUVENIRS);
    }

    private static MerchantOffer sale(int ruby, ItemStack output, int maxUses) {
        return new MerchantOffer(new ItemCost(HistoricalContent.RUBY.get(), ruby), output, maxUses, 0, 0);
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        if (!level().isClientSide) {
            // MerchantMenu has already consumed the payment. It is not lootable backpack stock.
            recordCompletedTrade();
            if (nextRestock == 0) nextRestock = level().getGameTime() + RESTOCK_TICKS;
            playSound(getNotifyTradeSound(), .55F, 1.0F);
        }
    }

    @Override public void notifyTradeUpdated(ItemStack stack) {}
    @Override public int getVillagerXp() { return 0; }
    @Override public void overrideXp(int xp) {}
    @Override public boolean showProgressBar() { return false; }
    @Override public SoundEvent getNotifyTradeSound() { return HistoricalContent.HUMAN_TRADE.get(); }
    @Override public boolean canRestock() { return true; }
    @Override public boolean isClientSide() { return level().isClientSide; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (offers != null) {
            var ops = registryAccess().createSerializationContext(NbtOps.INSTANCE);
            MerchantOffers.CODEC.encodeStart(ops, offers).result().ifPresent(data -> tag.put("WandererOffers", data));
        }
        if (nextRestock > 0) tag.putLong("WandererRestock", nextRestock);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setAppearance(Math.floorMod(appearance(), SKIN_COUNT));
        offers = null;
        if (tag.contains("WandererOffers")) {
            var ops = registryAccess().createSerializationContext(NbtOps.INSTANCE);
            offers = MerchantOffers.CODEC.parse(ops, tag.get("WandererOffers")).result().orElse(null);
            if (offers != null) expandSavedOffers(offers);
        }
        nextRestock = tag.getLong("WandererRestock");
        customer = null;
    }
}
