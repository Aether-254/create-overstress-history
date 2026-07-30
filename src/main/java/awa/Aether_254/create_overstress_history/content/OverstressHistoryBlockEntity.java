package awa.Aether_254.create_overstress_history.content;

import awa.Aether_254.create_overstress_history.OverstressHistoryConfig;
import awa.Aether_254.create_overstress_history.CreateOverstressHistory;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public final class OverstressHistoryBlockEntity extends KineticBlockEntity {
    private final Deque<NetworkSample> ringBuffer = new ArrayDeque<>();
    private final List<List<NetworkSample>> history = new ArrayList<>();
    private boolean previouslyOverstressed;

    public OverstressHistoryBlockEntity(BlockPos pos, BlockState state) {
        super(CreateOverstressHistory.HISTORY_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || !OverstressHistoryConfig.get().enabled
            || level.getGameTime() % 20 != 0 || !hasNetwork())
            return;
        KineticNetwork network = getOrCreateNetwork();
        if (network == null)
            return;
        float stress = network.calculateStress();
        float capacity = network.calculateCapacity();
        boolean overstressed = stress > capacity;
        ringBuffer.addLast(sample(network, stress, capacity));
        while (ringBuffer.size() > OverstressHistoryConfig.get().bufferSeconds)
            ringBuffer.removeFirst();
        if (overstressed && !previouslyOverstressed) {
            history.add(List.copyOf(ringBuffer));
            while (history.size() > OverstressHistoryConfig.get().maxHistoryRecords)
                history.removeFirst();
            setChanged();
            notifyUpdate();
        }
        if (previouslyOverstressed != overstressed)
            setChanged();
        previouslyOverstressed = overstressed;
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = 0;
        return 0;
    }

    public void showLatest(Player player) {
        if (history.isEmpty()) {
            player.displayClientMessage(Component.literal("No overstress events recorded.")
                .withStyle(ChatFormatting.GRAY), false);
            return;
        }
        List<NetworkSample> record = history.getLast();
        player.displayClientMessage(Component.literal("Latest overstress event (" + record.size() + " seconds)")
            .withStyle(ChatFormatting.GOLD), false);
        long end = record.getLast().gameTime;
        for (NetworkSample sample : record) {
            player.displayClientMessage(Component.literal(
                String.format(Locale.ROOT, "T-%ds: %.1f / %.1f SU",
                    (end - sample.gameTime) / 20, sample.stress, sample.capacity))
                .withStyle(ChatFormatting.AQUA), false);
            for (ConsumerSample consumer : sample.consumers) {
                player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                    "  %s: %.1f SU (%.1f%%)", consumer.blockId, consumer.stress, consumer.percent))
                    .withStyle(ChatFormatting.WHITE), false);
            }
        }
    }

    private NetworkSample sample(KineticNetwork network, float stress, float capacity) {
        int count = OverstressHistoryConfig.get().topConsumerCount;
        List<ConsumerSample> consumers = network.members.keySet().stream()
            .map(member -> {
                float componentStress = network.getActualStressOf(member);
                ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                    .getKey(member.getBlockState().getBlock());
                float percent = capacity <= 0 ? (componentStress > 0 ? 100 : 0) : componentStress / capacity * 100;
                return new ConsumerSample(id.toString(), member.getBlockPos(), componentStress, percent);
            })
            .filter(consumer -> consumer.stress > 0)
            .sorted(Comparator.comparingDouble(ConsumerSample::stress).reversed())
            .limit(count)
            .toList();
        return new NetworkSample(level.getGameTime(), stress, capacity, consumers);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        ListTag records = new ListTag();
        for (List<NetworkSample> record : history) {
            CompoundTag recordTag = new CompoundTag();
            ListTag samples = new ListTag();
            record.forEach(sample -> samples.add(sample.write()));
            recordTag.put("Samples", samples);
            records.add(recordTag);
        }
        tag.put("OverstressHistory", records);
        ListTag bufferedSamples = new ListTag();
        ringBuffer.forEach(sample -> bufferedSamples.add(sample.write()));
        tag.put("OverstressBuffer", bufferedSamples);
        tag.putBoolean("PreviouslyOverstressed", previouslyOverstressed);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("OverstressHistory", Tag.TAG_LIST)) {
            history.clear();
            for (Tag recordEntry : tag.getList("OverstressHistory", Tag.TAG_COMPOUND)) {
                List<NetworkSample> record = new ArrayList<>();
                for (Tag sampleEntry : ((CompoundTag) recordEntry).getList("Samples", Tag.TAG_COMPOUND))
                    record.add(NetworkSample.read((CompoundTag) sampleEntry));
                history.add(record);
            }
        }
        if (tag.contains("OverstressBuffer", Tag.TAG_LIST)) {
            ringBuffer.clear();
            for (Tag sampleEntry : tag.getList("OverstressBuffer", Tag.TAG_COMPOUND))
                ringBuffer.addLast(NetworkSample.read((CompoundTag) sampleEntry));
        }
        if (tag.contains("PreviouslyOverstressed", Tag.TAG_BYTE))
            previouslyOverstressed = tag.getBoolean("PreviouslyOverstressed");
    }

    private record NetworkSample(long gameTime, float stress, float capacity, List<ConsumerSample> consumers) {
        CompoundTag write() {
            CompoundTag tag = new CompoundTag();
            tag.putLong("Time", gameTime);
            tag.putFloat("Stress", stress);
            tag.putFloat("Capacity", capacity);
            ListTag list = new ListTag();
            consumers.forEach(consumer -> list.add(consumer.write()));
            tag.put("Consumers", list);
            return tag;
        }

        static NetworkSample read(CompoundTag tag) {
            List<ConsumerSample> consumers = new ArrayList<>();
            for (Tag entry : tag.getList("Consumers", Tag.TAG_COMPOUND))
                consumers.add(ConsumerSample.read((CompoundTag) entry));
            return new NetworkSample(tag.getLong("Time"), tag.getFloat("Stress"),
                tag.getFloat("Capacity"), consumers);
        }
    }

    private record ConsumerSample(String blockId, BlockPos pos, float stress, float percent) {
        CompoundTag write() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Block", blockId);
            tag.putInt("X", pos.getX());
            tag.putInt("Y", pos.getY());
            tag.putInt("Z", pos.getZ());
            tag.putFloat("Stress", stress);
            tag.putFloat("Percent", percent);
            return tag;
        }

        static ConsumerSample read(CompoundTag tag) {
            return new ConsumerSample(tag.getString("Block"),
                new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z")),
                tag.getFloat("Stress"), tag.getFloat("Percent"));
        }
    }
}
