package com.foam.relict.april;

import com.foam.relict.RelictMod;
import com.foam.relict.world.OldWorldKeys;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class MobTrophy {
    public static final TagKey<EntityType<?>> SUBJECTS = TagKey.create(Registries.ENTITY_TYPE, AprilContent.id("trophy_subjects"));
    private static final ResourceLocation RETIRED_REDSTONE_BUG = AprilContent.id("redstone_bug");

    private MobTrophy() {
    }

    public static List<ResourceLocation> subjects() {
        return BuiltInRegistries.ENTITY_TYPE.getTag(SUBJECTS).stream()
                .flatMap(HolderSet::stream).map(holder -> holder.unwrapKey().orElseThrow().location())
                .sorted().toList();
    }

    public static boolean validSubject(ResourceLocation id) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(id).filter(type -> type.is(SUBJECTS)).isPresent();
    }

    public static Data displayData(ItemStack stack) {
        return retainSubject(stack.get(AprilContent.TROPHY_DATA.get()));
    }

    static Data retainSubject(Data data) {
        return data != null && RETIRED_REDSTONE_BUG.equals(data.subject()) ? null : data;
    }

    public static ItemStack stack(Data data) {
        var stack = AprilContent.TROPHY_ITEM.get().getDefaultInstance();
        stack.set(AprilContent.TROPHY_DATA.get(), data);
        return stack;
    }

    public static boolean creativePlayer(Player player) {
        return player instanceof ServerPlayer serverPlayer ? serverPlayer.gameMode.isCreative() : player.isCreative();
    }

    public enum Grade implements StringRepresentable {
        GRASS(100), STONE(50), GOLD(25), DIAMOND(5), NETHERITE(1);

        private static final Grade[] GRADES = values();
        public static final Codec<Grade> CODEC = StringRepresentable.fromEnum(Grade::values);
        private final int weight;

        Grade(int weight) { this.weight = weight; }

        @Override
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }

        static Grade roll(RandomSource random) {
            int index = random.nextInt(181);
            for (Grade grade : GRADES) {
                index -= grade.weight;
                if (index < 0) return grade;
            }
            throw new IllegalStateException("Invalid trophy grade weights");
        }
    }

    public record Data(ResourceLocation subject, Grade grade, boolean shiny, boolean showBase) {
        public Data(ResourceLocation subject, Grade grade, boolean shiny) {
            this(subject, grade, shiny, true);
        }

        public static final Codec<Data> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                ResourceLocation.CODEC.fieldOf("subject").forGetter(Data::subject),
                Grade.CODEC.fieldOf("grade").forGetter(Data::grade),
                Codec.BOOL.optionalFieldOf("shiny", false).forGetter(Data::shiny),
                Codec.BOOL.optionalFieldOf("show_base", true).forGetter(Data::showBase)
        ).apply(builder, Data::new));

        public static Data roll(ResourceLocation subject, RandomSource random) {
            return random.nextInt(10) == 0 ? rollGuaranteed(subject, random) : null;
        }

        public static Data rollGuaranteed(ResourceLocation subject, RandomSource random) {
            return new Data(subject, Grade.roll(random), random.nextInt(100) == 0);
        }
    }

    private static final ResourceLocation WORN_ARMOR = AprilContent.id("mob_trophy_armor");
    private static final ResourceLocation WORN_TOUGHNESS = AprilContent.id("mob_trophy_armor_toughness");

    @SubscribeEvent
    public static void onArmorAttributes(ItemAttributeModifierEvent event) {
        var stack = event.getItemStack();
        if (!stack.is(AprilContent.TROPHY_ITEM.get())) return;
        var data = displayData(stack);
        if (data == null || !validSubject(data.subject())) {
            event.removeModifier(Attributes.ARMOR, WORN_ARMOR);
            event.removeModifier(Attributes.ARMOR_TOUGHNESS, WORN_TOUGHNESS);
            return;
        }
        double armor = switch (data.grade()) {
            case GRASS -> 2;
            case STONE -> 2.5;
            case GOLD -> 3;
            case DIAMOND -> 3.5;
            case NETHERITE -> 4;
        };
        event.replaceModifier(Attributes.ARMOR,
                new AttributeModifier(WORN_ARMOR, armor, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD);
        if (data.shiny()) {
            event.replaceModifier(Attributes.ARMOR_TOUGHNESS,
                    new AttributeModifier(WORN_TOUGHNESS, 2, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD);
        } else {
            event.removeModifier(Attributes.ARMOR_TOUGHNESS, WORN_TOUGHNESS);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        var mob = event.getEntity();
        if(mob instanceof com.foam.relict.prim.ManorKeeper) return;
        var level = mob.level();
        var subject = EntityType.getKey(mob.getType());
        if (!(event.getSource().getEntity() instanceof ServerPlayer)
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT) || !mob.getType().is(SUBJECTS)) return;
        if (!subject.getNamespace().equals("minecraft") && !level.dimension().equals(OldWorldKeys.OLD_WORLD)) return;
        Data data = mob.getType() == EntityType.ENDER_DRAGON || mob.getType() == EntityType.WITHER
                ? Data.rollGuaranteed(subject, mob.getRandom()) : Data.roll(subject, mob.getRandom());
        if (data == null) return;
        if (!data.shiny() && com.foam.relict.world.OldSky.blue(level) && mob.getRandom().nextInt(33) == 0)
            data = new Data(data.subject(), data.grade(), true, data.showBase());
        var stack = AprilContent.TROPHY_ITEM.get().getDefaultInstance();
        stack.set(AprilContent.TROPHY_DATA.get(), data);
        var drop = new ItemEntity(level, mob.getX(), mob.getY(), mob.getZ(), stack);
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }

    public static final class Item extends BlockItem implements net.minecraft.world.item.Equipable {
        public Item(MobTrophyBlock block, Properties properties) { super(block, properties); }

        @Override
        public net.minecraft.world.entity.EquipmentSlot getEquipmentSlot() {
            return net.minecraft.world.entity.EquipmentSlot.HEAD;
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
            if (entity instanceof ServerPlayer player && !creativePlayer(player) && !player.isSpectator())
                MobTrophyMenu.record(player, stack);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (player.isSpectator()) return super.use(level, player, hand);
            var stack = player.getItemInHand(hand);
            if (player.isShiftKeyDown()) {
                openTrophyMenu(player, hand);
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            if (player.getItemBySlot(getEquipmentSlot()).isEmpty()) {
                player.setItemSlot(getEquipmentSlot(), stack.copyWithCount(1));
                if (!player.getAbilities().instabuild) stack.shrink(1);
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            return super.use(level, player, hand);
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            var player = context.getPlayer();
            if (player == null || !canEdit(player)) return super.useOn(context);
            openTrophyMenu(player, context.getHand());
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        }

        private static boolean canEdit(Player player) {
            return creativePlayer(player) && player.isShiftKeyDown();
        }

        private static void openTrophyMenu(Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, ignored) ->
                        new MobTrophyMenu(id, inventory, hand), Component.translatable(creativePlayer(player)
                        ? "menu.relict.trophy.title" : "menu.relict.trophy.journal")));
            }
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            Data data = displayData(stack);
            return super.isFoil(stack) || data != null && data.shiny();
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            Data data = displayData(stack);
            if (data == null) return;
            var entity = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(data.subject());
            lines.add(entity.<Component>map(EntityType::getDescription).orElseGet(() -> Component.literal(data.subject().toString())));
            lines.add(Component.translatable("tooltip.relict.trophy." + data.grade().getSerializedName()));
            if (data.shiny()) lines.add(Component.translatable("tooltip.relict.trophy.shiny"));
            lines.add(Component.translatable("tooltip.relict.trophy.wear").withStyle(net.minecraft.ChatFormatting.GRAY));
            lines.add(Component.translatable("tooltip.relict.trophy.journal").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
}
