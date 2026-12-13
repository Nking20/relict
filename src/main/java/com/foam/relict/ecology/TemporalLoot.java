package com.foam.relict.ecology;

import com.foam.relict.registry.ModBlocks;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.world.OldWorldKeys;
import java.util.List;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

public final class TemporalLoot {
    private TemporalLoot(){}
    public static void onDrops(BlockDropsEvent event){
        var level=event.getLevel();var state=event.getState();
        if(!level.dimension().equals(OldWorldKeys.OLD_WORLD)||event.getDrops().isEmpty()||event.getBreaker()==null)return;
        // Only ores destroyed by their normal gem/dust drop; source-ore drops (including Silk Touch)
        // are excluded so placing and repeatedly re-mining an ore cannot farm free dust.
        if(!List.of(ModBlocks.COAL_ORE.get(),ModBlocks.REDSTONE_ORE.get(),ModBlocks.LAPIS_ORE.get(),ModBlocks.DIAMOND_ORE.get(),HistoricalContent.RUBY_ORE.get()).contains(state.getBlock())
                ||event.getDrops().stream().anyMatch(e->e.getItem().is(state.getBlock().asItem()))||level.random.nextInt(20)!=0)return;
        var p=event.getPos();event.getDrops().add(new ItemEntity(level,p.getX()+.5,p.getY()+.5,p.getZ()+.5,new ItemStack(EcologyContent.DUST.get())));
    }
}
