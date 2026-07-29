package awa.Aether_254.create_overstress_history.client;

import awa.Aether_254.create_overstress_history.OverstressHistoryConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

public final class OverstressHistoryConfigScreen {
    private OverstressHistoryConfigScreen() {
    }

    public static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> create(parent));
    }

    private static Screen create(Screen parent) {
        OverstressHistoryConfig.Data config = OverstressHistoryConfig.get();
        ConfigBuilder builder = ConfigBuilder.create().setParentScreen(parent)
            .setTitle(Component.literal("Create: Overstress History"));
        ConfigCategory category = builder.getOrCreateCategory(Component.literal("Recording"));
        ConfigEntryBuilder entries = builder.entryBuilder();
        category.addEntry(entries.startBooleanToggle(Component.literal("Enable recording"), config.enabled)
            .setDefaultValue(true).setSaveConsumer(value -> config.enabled = value).build());
        category.addEntry(entries.startIntField(Component.literal("Ring buffer seconds"), config.bufferSeconds)
            .setDefaultValue(5).setMin(5).setMax(300)
            .setSaveConsumer(value -> config.bufferSeconds = value).build());
        category.addEntry(entries.startIntField(Component.literal("Maximum history records"), config.maxHistoryRecords)
            .setDefaultValue(16).setMin(1).setMax(100)
            .setSaveConsumer(value -> config.maxHistoryRecords = value).build());
        category.addEntry(entries.startIntField(Component.literal("Consumers per sample"), config.topConsumerCount)
            .setDefaultValue(5).setMin(1).setMax(20)
            .setSaveConsumer(value -> config.topConsumerCount = value).build());
        builder.setSavingRunnable(OverstressHistoryConfig::save);
        return builder.build();
    }
}
