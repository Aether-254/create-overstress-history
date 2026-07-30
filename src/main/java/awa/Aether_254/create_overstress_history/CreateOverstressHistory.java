package awa.Aether_254.create_overstress_history;

import awa.Aether_254.create_overstress_history.client.OverstressHistoryConfigScreen;
import awa.Aether_254.create_overstress_history.content.OverstressHistoryBlock;
import awa.Aether_254.create_overstress_history.content.OverstressHistoryBlockEntity;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(CreateOverstressHistory.MOD_ID)
public final class CreateOverstressHistory {
    public static final String MOD_ID = "create_overstress_history";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final Supplier<OverstressHistoryBlock> HISTORY_BLOCK = BLOCKS.register(
        "overstress_history",
        () -> new OverstressHistoryBlock(BlockBehaviour.Properties.of()
            .strength(3.0f).sound(SoundType.METAL).noOcclusion()));
    public static final Supplier<BlockItem> HISTORY_ITEM = ITEMS.register(
        "overstress_history",
        () -> new BlockItem(HISTORY_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockEntityType<OverstressHistoryBlockEntity>> HISTORY_BLOCK_ENTITY =
        BLOCK_ENTITIES.register("overstress_history",
            () -> BlockEntityType.Builder.of(OverstressHistoryBlockEntity::new, HISTORY_BLOCK.get()).build(null));
    public static final Supplier<CreativeModeTab> MAIN_TAB = CREATIVE_TABS.register("main",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.create_overstress_history"))
            .icon(() -> HISTORY_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> output.accept(HISTORY_ITEM.get()))
            .build());

    public CreateOverstressHistory(IEventBus modBus, ModContainer container) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        CREATIVE_TABS.register(modBus);
        OverstressHistoryConfig.load();
        if (FMLEnvironment.dist == Dist.CLIENT)
            OverstressHistoryConfigScreen.register(container);
    }
}
