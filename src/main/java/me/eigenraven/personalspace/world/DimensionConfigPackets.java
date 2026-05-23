package me.eigenraven.personalspace.world;

import java.util.ArrayList;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.FlatLayerInfo;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public class DimensionConfigPackets {

    private static final int MAX_STRING = 256;

    private DimensionConfigPackets() {}

    static void write(DimensionConfig config, PacketBuffer pkt) {
        pkt.writeString(config.getSaveDirOverrideForPacket());
        pkt.writeInt(config.getSkyColor());
        pkt.writeFloat(config.getStarBrightness());
        pkt.writeVarInt(config.getRawBiomeId());
        pkt.writeVarInt(config.getDaylightCycle().ordinal());
        pkt.writeBoolean(config.isCloudsEnabled());
        pkt.writeVarInt(config.getSkyType().ordinal());
        pkt.writeBoolean(config.isWeatherEnabled());
        pkt.writeBoolean(config.isGeneratingVegetation());
        pkt.writeBoolean(config.isGeneratingTrees());
        pkt.writeBoolean(config.getAllowGenerationChanges());
        pkt.writeVarInt(config.getLayers().size());
        for (FlatLayerInfo info : config.getLayers()) {
            writeBlockStateToPacket(pkt, info.getLayerMaterial());
            pkt.writeVarInt(info.getLayerCount());
        }

        writeBlockStateToPacket(pkt, config.getBoundaryStateA());
        writeBlockStateToPacket(pkt, config.getBoundaryStateB());
        pkt.writeVarInt(config.getBoundaryChunkIntervalX());
        pkt.writeVarInt(config.getBoundaryChunkIntervalZ());

        pkt.writeVarInt(config.getGapWidth());
        pkt.writeVarInt(config.getGapPreset().ordinal());
        writeBlockStateToPacket(pkt, config.getGapStateA());
        writeBlockStateToPacket(pkt, config.getGapStateB());
        writeBlockStateToPacket(pkt, config.getGapStateC());

        pkt.writeBoolean(config.isCenterEnabled());
        pkt.writeVarInt(config.getCenterDirection().ordinal());
        writeBlockStateToPacket(pkt, config.getCenterState());
    }

    static void readInto(DimensionConfig config, PacketBuffer pkt) {
        config.setSaveDirOverride(pkt.readString(MAX_STRING));
        config.setNeedsSavingForPacket(true);
        config.setSkyColor(pkt.readInt());
        config.setStarBrightness(pkt.readFloat());
        config.setBiomeId(Biome.getBiomeForId(pkt.readVarInt()).getBiomeName());
        config.setDaylightCycle(DimensionConfig.DaylightCycle.fromOrdinal(pkt.readVarInt()));
        config.setCloudsEnabled(pkt.readBoolean());
        config.setSkyType(DimensionConfig.SkyType.fromOrdinal(pkt.readVarInt()));
        config.setWeatherEnabled(pkt.readBoolean());
        config.setGeneratingVegetation(pkt.readBoolean());
        config.setGeneratingTrees(pkt.readBoolean());
        config.setAllowGenerationChanges(pkt.readBoolean());
        config.setLayersFromPacket(readLayers(pkt));

        config.setBoundaryStateA(readBlockStateFromPacket(pkt));
        config.setBoundaryStateB(readBlockStateFromPacket(pkt));
        config.setBoundaryChunkIntervalX(pkt.readVarInt());
        config.setBoundaryChunkIntervalZ(pkt.readVarInt());

        config.setGapWidth(pkt.readVarInt());
        config.setGapPreset(DimensionConfig.GapPreset.fromOrdinal(pkt.readVarInt()));
        config.setGapStateA(readBlockStateFromPacket(pkt));
        config.setGapStateB(readBlockStateFromPacket(pkt));
        config.setGapStateC(readBlockStateFromPacket(pkt));

        config.setCenterEnabled(pkt.readBoolean());
        config.setCenterDirection(DimensionConfig.CenterDirection.fromOrdinal(pkt.readVarInt()));
        config.setCenterState(readBlockStateFromPacket(pkt));
    }

    private static void writeBlockStateToPacket(PacketBuffer pkt, IBlockState state) {
        Block block = state.getBlock();
        pkt.writeString(block.getRegistryName().toString());
        pkt.writeVarInt(block.getMetaFromState(state));
    }

    @SuppressWarnings("deprecation")
    private static IBlockState readBlockStateFromPacket(PacketBuffer pkt) {
        ResourceLocation location = new ResourceLocation(pkt.readString(MAX_STRING));
        int meta = pkt.readVarInt();
        Block block = ForgeRegistries.BLOCKS.getValue(location);
        if (block == null)
            return null;
        return block.getStateFromMeta(meta);
    }

    static DimensionConfig fromPacket(PacketBuffer pkt) {
        DimensionConfig config = new DimensionConfig();
        readInto(config, pkt);
        return config;
    }

    private static ArrayList<FlatLayerInfo> readLayers(PacketBuffer pkt) {
        int layerCount = pkt.readVarInt();
        ArrayList<FlatLayerInfo> layers = new ArrayList<>(layerCount);
        int y = 0;
        for (int layerI = 0; layerI < layerCount; ++layerI) {
            IBlockState state = readBlockStateFromPacket(pkt);
            if (state == null) {
                state = Blocks.AIR.getDefaultState();
            }
            int count = pkt.readVarInt();
            FlatLayerInfo info = new FlatLayerInfo(3, count, state.getBlock(), state.getBlock().getMetaFromState(state));
            info.setMinY(y);
            layers.add(info);
            y += count;
        }
        return layers;
    }
}
