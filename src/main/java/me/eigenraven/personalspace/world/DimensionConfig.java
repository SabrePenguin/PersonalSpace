package me.eigenraven.personalspace.world;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import net.minecraft.block.Block;
import net.minecraft.block.BlockColored;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.DimensionType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.FlatLayerInfo;
import net.minecraft.world.storage.WorldInfo;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.apache.commons.lang3.tuple.MutablePair;

import com.google.common.collect.Lists;

import me.eigenraven.personalspace.CommonProxy;
import me.eigenraven.personalspace.PersonalSpaceMod;
import me.eigenraven.personalspace.config.AllowedBlock;
import me.eigenraven.personalspace.config.AllowedBlockRules;
import me.eigenraven.personalspace.config.Config;

import javax.annotation.Nullable;

/**
 * Current world generation settings for a given dimension
 */
public class DimensionConfig {

    public enum SkyType {

        VANILLA(null, null),
        BARNADA_C("galaxyspace.BarnardsSystem.planets.barnardaC.dimension.sky.SkyProviderBarnardaC",
                "galaxyspace.BarnardsSystem.planets.barnardaC.dimension.sky.CloudProviderBarnardaC"),
        GARDEN_OF_GLASS("vazkii.botania.client.render.world.SkyblockSkyRenderer", null),;

        public final String skyProvider, cloudProvider;
        private Boolean isLoaded = null;

        SkyType(String skyProvider, String cloudProvider) {
            this.skyProvider = skyProvider;
            this.cloudProvider = cloudProvider;
        }

        public static SkyType fromOrdinal(int ord) {
            return (ord < 0 || ord >= values().length) ? SkyType.VANILLA : values()[ord];
        }

        public boolean isLoaded() {
            if (skyProvider == null && cloudProvider == null) {
                return true;
            }
            if (isLoaded == null) {
                try {
                    Class<?> skyClass;
                    if (skyProvider != null) skyClass = Class.forName(skyProvider);
                    Class<?> cloudClass;
                    if (cloudProvider != null) cloudClass = Class.forName(cloudProvider);
                    isLoaded = Boolean.TRUE;
                } catch (ClassNotFoundException e) {
                    isLoaded = Boolean.FALSE;
                }
            }
            return isLoaded;
        }

        private Object makeClass(String name) {
            if (name == null || !isLoaded()) {
                return null;
            }
            try {
                Class<?> klass = Class.forName(name);
                return klass.newInstance();
            } catch (ClassNotFoundException | InstantiationException | IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        public Object makeSkyProvider() {
            return makeClass(skyProvider);
        }

        public Object makeCloudProvider() {
            return makeClass(cloudProvider);
        }

        public String getButtonText() {
            return this.toString().substring(0, 1);
        }

        public String getButtonTooltip() {
            return I18n.format("gui.personalWorld.skyType." + this);
        }
    }

    public enum DaylightCycle {

        SUN,
        MOON,
        CYCLE;

        DaylightCycle() {

        }

        public static DaylightCycle fromOrdinal(int ordinal) {
            return (ordinal < 0 || ordinal >= values().length) ? DaylightCycle.CYCLE : values()[ordinal];
        }
    }

    public enum GapPreset {

        ROAD,
        SOLID;

        GapPreset() {}

        public static GapPreset fromOrdinal(int ordinal) {
            return (ordinal < 0 || ordinal >= values().length) ? GapPreset.ROAD : values()[ordinal];
        }
    }

    public enum CenterDirection {

        SE, // x+ z+ (default)
        SW, // x- z+
        NE, // x+ z-
        NW; // x- z-

        CenterDirection() {}

        public static CenterDirection fromOrdinal(int ordinal) {
            return (ordinal < 0 || ordinal >= values().length) ? CenterDirection.SE : values()[ordinal];
        }
    }

    private String saveDirOverride = "";
    private int skyColor = 0xc0d8ff;
    private float starBrightness = 1.0F;
    private boolean weatherEnabled = false;
    private DaylightCycle daylightCycle = DaylightCycle.CYCLE;
    private boolean cloudsEnabled = true;
    private SkyType skyType = SkyType.VANILLA;
    private boolean generatingVegetation = false;
    private boolean generatingTrees = false;
    private boolean allowGenerationChanges = false;
    private String biomeId = "Plains";
    private ArrayList<FlatLayerInfo> layers = Lists.newArrayList();

    private long worldTime = 0;
    private boolean raining = false;
    private int rainTime = 0;
    private boolean thundering = false;
    private int thunderTime = 0;
    private boolean timeDataPersisted = false;

    private IBlockState boundaryStateA = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.YELLOW);
    private IBlockState boundaryStateB = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.BLACK);
    private int boundaryChunkIntervalX = 0;
    private int boundaryChunkIntervalZ = 0;

    private int gapWidth = 0;
    private GapPreset gapPreset = GapPreset.ROAD;
    private IBlockState gapStateA = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.BLACK);
    private IBlockState gapStateB = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.WHITE);
    private IBlockState gapStateC = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.WHITE);

    private boolean centerEnabled = false;
    private CenterDirection centerDirection = CenterDirection.SE;
    private IBlockState centerState = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.RED);

    private boolean needsSaving = true;

    public static final String PRESET_UW_VOID = "";
    public static final String PRESET_UW_GARDEN = "minecraft:bedrock;minecraft:dirt*3;minecraft:grass";
    public static final String PRESET_UW_MINING = "minecraft:bedrock*4;minecraft:stone*58;minecraft:dirt;minecraft:grass";
    public static final Pattern VALIDATION_PATTERN = Pattern
        .compile("^(\\d+\\*)?[a-z0-9_-]+:[a-z0-9_-]+(:\\d+)?(,(\\d+\\*)?[a-z0-9_-]+:[a-z0-9_-]+(:\\d+)?)*$");
    public static final Pattern PRESET_VALIDATION_PATTERN = Pattern
            .compile("^([^:\\*;]+:[^:\\*;]+(:\\d+)?(\\*\\d+)?;)*([^:\\*;]+:[^:\\*;]+(:\\d+)?(\\*\\d+)?)?$");

    public DimensionConfig() {}

    public void writeToPacket(PacketBuffer pkt) {
        DimensionConfigPackets.write(this, pkt);
    }

    public void readFromPacket(PacketBuffer pkt) {
        DimensionConfigPackets.readInto(this, pkt);
    }

    /**
     * @return Loaded dimension ID
     */
    public int syncWithFile(File file, boolean write, int dimId) {
        final String VISUAL = "visual";
        final String WORLDGEN = "worldgen";
        final String BOUNDARY = "boundary";
        Configuration cfg = new Configuration(file);
        Property cur;

        cur = cfg.get(VISUAL, "skyColor", skyColor, "", 0, 0xFFFFFF);
        if (write) {
            cur.set(skyColor);
        } else {
            setSkyColor(cur.getInt());
        }

        cur = cfg.get(VISUAL, "starBrightness", starBrightness, "", 0.0F, 1.0F);
        if (write) {
            cur.set(starBrightness);
        } else {
            setStarBrightness((float) cur.getDouble());
        }

        cur = cfg.get(WORLDGEN, "biomeId", getBiomeId());
        if (write) {
            cur.set(getBiomeId());
        } else {
            setBiomeId(cur.getString());
        }

        cur = cfg.get(VISUAL, "weatherEnabled", weatherEnabled, "");
        if (write) {
            cur.set(weatherEnabled);
        } else {
            setWeatherEnabled(cur.getBoolean());
        }

        cur = cfg.get(VISUAL, "daylightCycle", daylightCycle.ordinal(), "");
        if (write) {
            cur.set(daylightCycle.ordinal());
        } else {
            setDaylightCycle(DaylightCycle.fromOrdinal(cur.getInt()));
        }

        // handle old nightTime config
        if (cfg.hasKey(VISUAL, "nightTime")) {
            if (write) {
                cfg.getCategory(VISUAL).remove("nightTime");
            } else {
                boolean isNight = cfg.getCategory(VISUAL).get("nightTime").getBoolean();
                setDaylightCycle(isNight ? DaylightCycle.MOON : DaylightCycle.SUN);
                needsSaving = true;
            }
        }

        cur = cfg.get(VISUAL, "cloudsEnabled", cloudsEnabled, "");
        if (write) {
            cur.set(cloudsEnabled);
        } else {
            setCloudsEnabled(cur.getBoolean());
        }

        cur = cfg.get(VISUAL, "skyType", skyType.ordinal(), "");
        if (write) {
            cur.set(skyType.ordinal());
        } else {
            setSkyType(SkyType.fromOrdinal(cur.getInt()));
        }

        cur = cfg.get(WORLDGEN, "generatingTrees", generatingTrees, "");
        if (write) {
            cur.set(generatingTrees);
        } else {
            setGeneratingTrees(cur.getBoolean());
        }

        cur = cfg.get(WORLDGEN, "generatingVegetation", generatingVegetation, "");
        if (write) {
            cur.set(generatingVegetation);
        } else {
            setGeneratingVegetation(cur.getBoolean());
        }

        cur = cfg.get(
                WORLDGEN,
                "allowGenerationChanges",
                allowGenerationChanges,
                "One-time-use permission to change generation settings on the world");
        if (write) {
            cur.set(allowGenerationChanges);
        } else {
            setAllowGenerationChanges(cur.getBoolean());
        }

        cur = cfg.get(WORLDGEN, "layers", getLayersAsString());
        if (write) {
            cur.set(getLayersAsString());
        } else {
            setLayers(cur.getString());
        }

        cur = cfg.get(BOUNDARY, "stateA", getStringBoundaryA());
        if (write) {
            cur.set(getStringBoundaryA());
        } else {
            setGapStateA(blockFromString(cur.getString()));
        }

        cur = cfg.get(BOUNDARY, "stateB", getStringBoundaryB());
        if (write) {
            cur.set(getStringBoundaryB());
        } else {
            setGapStateA(blockFromString(cur.getString()));
        }

        cur = cfg.get(BOUNDARY, "chunkIntervalX", getBoundaryChunkIntervalX(), "", 0, 20);
        if (write) {
            cur.set(getBoundaryChunkIntervalX());
        } else {
            setBoundaryChunkIntervalX(cur.getInt());
        }

        cur = cfg.get(BOUNDARY, "chunkIntervalZ", getBoundaryChunkIntervalZ(), "", 0, 20);
        if (write) {
            cur.set(getBoundaryChunkIntervalZ());
        } else {
            setBoundaryChunkIntervalZ(cur.getInt());
        }

        final String GAP = "gap";

        cur = cfg.get(GAP, "width", getGapWidth(), "", 0, 5);
        if (write) {
            cur.set(getGapWidth());
        } else {
            setGapWidth(cur.getInt());
        }

        cur = cfg.get(GAP, "preset", getGapPreset().ordinal(), "");
        if (write) {
            cur.set(getGapPreset().ordinal());
        } else {
            setGapPreset(GapPreset.fromOrdinal(cur.getInt()));
        }

        cur = cfg.get(GAP, "stateA", getStringGapA());
        if (write) {
            cur.set(getStringGapA());
        } else {
            setGapStateA(blockFromString(cur.getString()));
        }

        cur = cfg.get(GAP, "stateB", getStringGapB());
        if (write) {
            cur.set(getStringGapB());
        } else {
            setGapStateA(blockFromString(cur.getString()));
        }

        cur = cfg.get(GAP, "stateC", getStringGapC());
        if (write) {
            cur.set(getStringGapC());
        } else {
            setGapStateA(blockFromString(cur.getString()));
        }

        final String CENTER = "center";

        cur = cfg.get(CENTER, "enabled", isCenterEnabled(), "");
        if (write) {
            cur.set(isCenterEnabled());
        } else {
            setCenterEnabled(cur.getBoolean());
        }

        cur = cfg.get(CENTER, "direction", getCenterDirection().ordinal(), "");
        if (write) {
            cur.set(getCenterDirection().ordinal());
        } else {
            setCenterDirection(CenterDirection.fromOrdinal(cur.getInt()));
        }

        cur = cfg.get(CENTER, "state", getStringCenter());
        if (write) {
            cur.set(getStringCenter());
        } else {
            setGapStateA(blockFromString(cur.getString()));
        }

        final String TIME = "time";
        final boolean hasTimeData = !write && cfg.hasCategory(TIME);

        if (write && timeDataPersisted) {
            cur = cfg.get(TIME, "worldTime", String.valueOf(worldTime), "");
            cur.set(String.valueOf(worldTime));
            cur = cfg.get(TIME, "raining", raining, "");
            cur.set(raining);
            cur = cfg.get(TIME, "rainTime", rainTime, "");
            cur.set(rainTime);
            cur = cfg.get(TIME, "thundering", thundering, "");
            cur.set(thundering);
            cur = cfg.get(TIME, "thunderTime", thunderTime, "");
            cur.set(thunderTime);
        } else if (!write && hasTimeData) {
            try {
                cur = cfg.get(TIME, "worldTime", String.valueOf(worldTime), "");
                worldTime = Long.parseLong(cur.getString());
                cur = cfg.get(TIME, "raining", raining, "");
                raining = cur.getBoolean();
                cur = cfg.get(TIME, "rainTime", rainTime, "");
                rainTime = cur.getInt();
                cur = cfg.get(TIME, "thundering", thundering, "");
                thundering = cur.getBoolean();
                cur = cfg.get(TIME, "thunderTime", thunderTime, "");
                thunderTime = cur.getInt();
                timeDataPersisted = true;
            } catch (NumberFormatException e) {
                PersonalSpaceMod.LOG.warn("Invalid time data in config, will initialize from world", e);
                resetTimeFields();
            }
        }

        cur = cfg.get(WORLDGEN, "dimId", dimId);
        if (write) {
            cur.set(dimId);
        } else {
            dimId = cur.getInt();
        }

        if (write) {
            cfg.save();
            needsSaving = false;
        }
        return dimId;
    }

    public static DimensionConfig fromPacket(PacketBuffer pkt) {
        return DimensionConfigPackets.fromPacket(pkt);
    }

    String getSaveDirOverrideForPacket() {
        return saveDirOverride == null ? "" : saveDirOverride;
    }

    void setLayersFromPacket(ArrayList<FlatLayerInfo> layers) {
        this.layers = layers;
    }

    void setNeedsSavingForPacket(boolean needsSaving) {
        this.needsSaving = needsSaving;
    }

    public boolean copyFrom(DimensionConfig source, boolean copySaveInfo, boolean copyVisualInfo,
            boolean copyGenerationInfo) {
        this.needsSaving = false;
        if (copySaveInfo) {
            this.saveDirOverride = source.saveDirOverride;
        }
        if (copyVisualInfo) {
            this.setSkyColor(source.getSkyColor());
            this.setStarBrightness(source.getStarBrightness());
            this.setDaylightCycle(source.getDaylightCycle());
            this.setCloudsEnabled(source.isCloudsEnabled());
            this.setSkyType(source.getSkyType());
            this.setWeatherEnabled(source.isWeatherEnabled());
        }
        if (copyGenerationInfo) {
            this.setAllowGenerationChanges(source.getAllowGenerationChanges());
            this.setBiomeId(source.getBiomeId());
            this.setGeneratingTrees(source.isGeneratingTrees());
            this.setGeneratingVegetation(source.isGeneratingVegetation());
            this.layers = source.layers;
            this.setBoundaryStateA(source.getBoundaryStateA());
            this.setBoundaryStateB(source.getBoundaryStateB());
            this.setBoundaryChunkIntervalX(source.getBoundaryChunkIntervalX());
            this.setBoundaryChunkIntervalZ(source.getBoundaryChunkIntervalZ());

            this.setGapWidth(source.getGapWidth());
            this.setGapPreset(source.getGapPreset());
            this.setGapStateA(source.getGapStateA());
            this.setGapStateB(source.getGapStateB());
            this.setGapStateC(source.getGapStateC());

            this.setCenterEnabled(source.isCenterEnabled());
            this.setCenterDirection(source.getCenterDirection());
            this.setCenterState(source.getCenterState());

            this.needsSaving = true;
        }
        boolean modified = this.needsSaving;
        this.needsSaving = true;
        return modified;
    }

    public void registerWithDimensionManager(int dimId, boolean isClient) {
        if (!DimensionManager.isDimensionRegistered(dimId)) {
            DimensionType type = DimensionType.register("personalworld" + dimId, "_personalworld", dimId, PersonalWorldProvider.class, false);
            DimensionManager.registerDimension(dimId, type);
            if (Config.debugLogging) {
                PersonalSpaceMod.LOG
                        .info("DimensionConfig registered for dim {}, client {}", dimId, isClient, new Throwable());
            }
        }
        synchronized (CommonProxy.getDimensionConfigObjects(isClient)) {
            if (!CommonProxy.getDimensionConfigObjects(isClient).containsKey(dimId)) {
                CommonProxy.getDimensionConfigObjects(isClient).put(dimId, this);
            } else {
                CommonProxy.getDimensionConfigObjects(isClient).get(dimId).copyFrom(this, true, true, true);
            }
        }
    }

    public static int nextFreeDimId() {
        AtomicInteger nextIdV = new AtomicInteger(Config.firstDimensionId);
        CommonProxy.getDimensionConfigObjects(false).forEachKey(id -> {
            if (nextIdV.get() <= id) {
                nextIdV.set(id + 1);
            }
            return true;
        });
        int nextId = nextIdV.get();
        while (DimensionManager.isDimensionRegistered(nextId) && nextId < Integer.MAX_VALUE - 1) {
            ++nextId;
        }
        assert !DimensionManager.isDimensionRegistered(nextId);
        return nextId;
    }

    public static DimensionConfig getForDimension(int dimId, boolean isClient) {
        synchronized (CommonProxy.getDimensionConfigObjects(isClient)) {
            return CommonProxy.getDimensionConfigObjects(isClient).get(dimId);
        }
    }

    public void setSaveDirOverride(String override) {
        if (override == null) {
            override = "";
        }
        this.saveDirOverride = override;
    }

    public String getSaveDir(int dimId) {
        return (saveDirOverride != null && !saveDirOverride.isEmpty()) ? saveDirOverride
                : String.format("PERSONAL_DIM_%d", dimId);
    }

    public float getStarBrightness() {
        return starBrightness;
    }

    public void setStarBrightness(float starBrightness) {
        if (starBrightness != this.starBrightness) {
            this.needsSaving = true;
            this.starBrightness = MathHelper.clamp(starBrightness, 0.0F, 1.0F);
        }
    }

    public int getSkyColor() {
        return skyColor;
    }

    public void setSkyColor(int skyColor) {
        if (skyColor != this.skyColor) {
            this.needsSaving = true;
            this.skyColor = MathHelper.clamp(skyColor, 0, 0xFFFFFF);
        }
    }

    public boolean isWeatherEnabled() {
        return weatherEnabled;
    }

    public void setWeatherEnabled(boolean weatherEnabled) {
        if (this.weatherEnabled != weatherEnabled) {
            this.needsSaving = true;
            this.weatherEnabled = weatherEnabled;
        }
    }

    public DaylightCycle getDaylightCycle() {
        return daylightCycle;
    }

    public void setDaylightCycle(DaylightCycle cycle) {
        if (this.daylightCycle != cycle) {
            this.needsSaving = true;
            this.daylightCycle = cycle;
        }
    }

    public boolean isNightTime() {
        return daylightCycle == DaylightCycle.MOON;
    }

    public boolean isCloudsEnabled() {
        return cloudsEnabled;
    }

    public void setCloudsEnabled(boolean cloudsEnabled) {
        if (this.cloudsEnabled != cloudsEnabled) {
            this.needsSaving = true;
            this.cloudsEnabled = cloudsEnabled;
        }
    }

    public SkyType getSkyType() {
        return skyType;
    }

    public void setSkyType(SkyType skyType) {
        if (this.skyType != skyType) {
            this.needsSaving = true;
            this.skyType = skyType;
        }
    }

    public boolean isGeneratingVegetation() {
        return generatingVegetation;
    }

    public void setGeneratingVegetation(boolean generatingVegetation) {
        if (this.generatingVegetation != generatingVegetation) {
            this.needsSaving = true;
            this.generatingVegetation = generatingVegetation;
        }
    }

    public boolean isGeneratingTrees() {
        return generatingTrees;
    }

    public void setGeneratingTrees(boolean generatingTrees) {
        if (this.generatingTrees != generatingTrees) {
            this.needsSaving = true;
            this.generatingTrees = generatingTrees;
        }
    }

    public String getBiomeId() {
        return biomeId;
    }

    public int getRawBiomeId() {
        for (Biome biome: ForgeRegistries.BIOMES.getValuesCollection()) {
            if (biome != null && biome.getBiomeName().equalsIgnoreCase(biomeId))
                return Biome.getIdForBiome(biome);
        }
        return 1;
    }

    public void setBiomeId(String biomeId) {
        if (biomeId == null) {
            biomeId = "Plains";
        }
        if (!this.biomeId.equalsIgnoreCase(biomeId)) {
            this.needsSaving = true;
            this.biomeId = biomeId;
        }
    }

    public boolean getAllowGenerationChanges() {
        return allowGenerationChanges;
    }

    public void setAllowGenerationChanges(boolean allowGenerationChanges) {
        if (this.allowGenerationChanges != allowGenerationChanges) {
            this.needsSaving = true;
            this.allowGenerationChanges = allowGenerationChanges;
        }
    }

    public boolean needsSaving() {
        return needsSaving;
    }

    public long getWorldTime() {
        return worldTime;
    }

    public void setWorldTime(long worldTime) {
        this.worldTime = worldTime;
    }

    public boolean isRaining() {
        return raining;
    }

    public void setRaining(boolean raining) {
        this.raining = raining;
    }

    public int getRainTime() {
        return rainTime;
    }

    public void setRainTime(int rainTime) {
        this.rainTime = rainTime;
    }

    public boolean isThundering() {
        return thundering;
    }

    public void setThundering(boolean thundering) {
        this.thundering = thundering;
    }

    public int getThunderTime() {
        return thunderTime;
    }

    public void setThunderTime(int thunderTime) {
        this.thunderTime = thunderTime;
    }

    public boolean isTimeDataPersisted() {
        return timeDataPersisted;
    }

    public void markDirty() {
        this.needsSaving = true;
    }

    public void captureTimeFrom(WorldInfo info) {
        worldTime = info.getWorldTime();
        raining = info.isRaining();
        rainTime = info.getRainTime();
        thundering = info.isThundering();
        thunderTime = info.getThunderTime();
        timeDataPersisted = true;
    }

    public void applyTimeTo(WorldInfo info) {
        info.setWorldTime(worldTime);
        info.setRaining(raining);
        info.setRainTime(rainTime);
        info.setThundering(thundering);
        info.setThunderTime(thunderTime);
    }

    public boolean hasTimeChanged(WorldInfo info) {
        return worldTime != info.getWorldTime() || raining != info.isRaining()
                || rainTime != info.getRainTime()
                || thundering != info.isThundering()
                || thunderTime != info.getThunderTime();
    }

    private void resetTimeFields() {
        worldTime = 0;
        raining = false;
        rainTime = 0;
        thundering = false;
        thunderTime = 0;
        timeDataPersisted = false;
    }

    public static ArrayList<FlatLayerInfo> parseLayers(String preset) {
        if (preset == null) {
            return Lists.newArrayList();
        }
        preset = preset.replaceAll("\\s+", "");
        if (preset.isEmpty() || !VALIDATION_PATTERN.matcher(preset).matches()) {
            return Lists.newArrayList();
        }
        ArrayList<FlatLayerInfo> infos = new ArrayList<>();
        int currY = 0;
        for (String layerStr : preset.split(",")) {
            if (layerStr.isEmpty()) {
                continue;
            }
            // Format: modid:block:meta*count or modid:block*count (meta defaults to 0)
            // Format: count*modid:block:meta
            String[] components = layerStr.split("\\*", 2);
            int blockCount = 1;
            String blockPart;
            if (components.length > 1) {
                try {
                    blockCount = Integer.parseInt(components[0]);
                } catch (NumberFormatException nfe) {
                    return Lists.newArrayList();
                }
                blockPart = components[1];
            } else {
                blockPart = components[0];
            }
            blockCount = MathHelper.clamp(blockCount, 1, 255);
            IBlockState parsedBlock = parseBlock(blockPart);
            if (parsedBlock == null) {
                return Lists.newArrayList();
            }
            Block block = parsedBlock.getBlock();
            FlatLayerInfo info = new FlatLayerInfo(3, blockCount, parsedBlock.getBlock(), block.getMetaFromState(parsedBlock));
            info.setMinY(currY);
            infos.add(info);
            currY += blockCount;
            if (currY > 255) {
                break;
            }
        }
        return infos;
    }

    public List<FlatLayerInfo> getLayers() {
        return Collections.unmodifiableList(this.layers);
    }

    public List<FlatLayerInfo> getMutableLayers() {
        return this.layers;
    }

    public static String layersToString(List<FlatLayerInfo> layers) {
        StringBuilder b = new StringBuilder();
        for (FlatLayerInfo info : layers) {
            int count = info.getLayerCount();
            if (count < 1) {
                continue;
            }
            IBlockState blockState = info.getLayerMaterial();
            ResourceLocation location = blockState.getBlock().getRegistryName();
            if (location == null) {
                location = new ResourceLocation("minecraft:air");
            }
            if (count > 1) {
                b.append('*');
                b.append(count);
            }
            b.append(location);
            int meta = blockState.getBlock().getMetaFromState(blockState);
            if (meta != 0) {
                b.append(':');
                b.append(meta);
            }
            b.append(',');
        }
        if (b.length() > 0) {
            b.deleteCharAt(b.length() - 1);
        }
        return b.toString();
    }

    public String getLayersAsString() {
        return layersToString(this.layers);
    }

    /**
     * Encodes a block name and meta into modid:name:meta format (meta omitted if 0).
     */
    private static String encodeBlock(String blockName, int meta) {
        return meta != 0 ? blockName + ":" + meta : blockName;
    }

    private static String encodeBlockstate(IBlockState state) {
        Block block = state.getBlock();
        int meta = block.getMetaFromState(state);
        return meta != 0 ? block.getRegistryName() + ":" + meta : block.getRegistryName().toString();
    }

    /**
     * Parses a block string in modid:name or modid:name:meta format.
     */
    @SuppressWarnings("deprecation")
    private static @Nullable IBlockState parseBlock(String blockStr) {
        String[] segments = blockStr.split(":");
        String modid = segments[0];
        String blockName = segments[1];
        ResourceLocation location = new ResourceLocation(modid, blockName);
        Block block = ForgeRegistries.BLOCKS.getValue(location);
        if (block == null)
            return null;
        if (segments.length == 3) {
            try {
                return block.getStateFromMeta(Integer.parseInt(segments[2]));
            } catch (NumberFormatException nf) {
                PersonalSpaceMod.LOG.warn("Not a valid metadata, returning default state");
                return block.getDefaultState();
            }
        }
        return block.getDefaultState();
    }

    /**
     * Encodes all generation settings (layers + boundary + gap + center) into a single string for copy/paste
     * convenience. Format:
     * layers_part|B,blockA,blockB,intervalX,intervalZ|G,width,preset,blockA,blockB,blockC|C,enabled,dir,block where
     * each block is modid:name or modid:name:meta (meta omitted if 0). The center section is omitted when no center
     * marker block is configured.
     */
    public String getFullPresetString() {
        StringBuilder sb = new StringBuilder();
        sb.append(getLayersAsString());
        // Boundary section
        sb.append("|B,");
        sb.append(encodeBlockstate(getBoundaryStateA())).append(',');
        sb.append(encodeBlockstate(getBoundaryStateB())).append(',');
        sb.append(getBoundaryChunkIntervalX()).append(',').append(getBoundaryChunkIntervalZ());
        // Gap section
        sb.append("|G,");
        sb.append(getGapWidth()).append(',').append(getGapPreset().ordinal()).append(',');
        sb.append(encodeBlockstate(getGapStateA())).append(',');
        sb.append(encodeBlockstate(getGapStateB())).append(',');
        sb.append(encodeBlockstate(getGapStateC()));
        // Center section
        if (isCenterEnabled() && getCenterState().getBlock() != Blocks.AIR) {
            sb.append("|C,");
            sb.append(1).append(',').append(getCenterDirection().ordinal()).append(',');
            sb.append(encodeBlockstate(getCenterState()));
        }
        return sb.toString();
    }

    /**
     * Extracts the layers-only part from a full preset string (before the first '|').
     */
    public static String extractLayersPart(String fullPreset) {
        if (fullPreset == null) return "";
        int pipe = fullPreset.indexOf('|');
        return pipe >= 0 ? fullPreset.substring(0, pipe) : fullPreset;
    }

    /**
     * Returns true if the string contains extended settings (boundary/gap/center sections).
     */
    public static boolean hasExtendedSettings(String fullPreset) {
        return fullPreset != null && fullPreset.contains("|");
    }

    /**
     * Applies extended settings (boundary/gap/center) from a full preset string. Either all present sections are
     * applied or none of them are.
     */
    public void applyExtendedSettings(String fullPreset) {
        if (fullPreset == null || !fullPreset.contains("|")) return;

        DimensionConfig parsedConfig = new DimensionConfig();
        parsedConfig.copyFrom(this, false, false, true);
        if (!applyExtendedSettingsSections(fullPreset.split("\\|"), parsedConfig)) {
            return;
        }

        copyFrom(parsedConfig, false, false, true);
    }

    private static boolean applyExtendedSettingsSections(String[] sections, DimensionConfig target) {
        for (int i = 1; i < sections.length; i++) {
            String section = sections[i];
            if (section.isEmpty()) continue;
            String[] parts = section.split(",", -1);
            String type = parts[0];
            try {
                switch (type) {
                    case "B":
                        if (parts.length < 5) {
                            return false;
                        }
                        IBlockState blockA = parseBlock(parts[1]);
                        target.setBoundaryStateA(blockA);
                        IBlockState blockB = parseBlock(parts[2]);
                        target.setBoundaryStateB(blockB);
                        target.setBoundaryChunkIntervalX(Integer.parseInt(parts[3]));
                        target.setBoundaryChunkIntervalZ(Integer.parseInt(parts[4]));
                        break;
                    case "G":
                        if (parts.length < 6) {
                            return false;
                        }
                        target.setGapWidth(Integer.parseInt(parts[1]));
                        target.setGapPreset(GapPreset.fromOrdinal(Integer.parseInt(parts[2])));
                        IBlockState gA = parseBlock(parts[3]);
                        target.setGapStateA(gA);
                        IBlockState gB = parseBlock(parts[3]);
                        target.setGapStateB(gB);
                        IBlockState gC = parseBlock(parts[3]);
                        target.setGapStateC(gC);
                        break;
                    case "C":
                        if (parts.length < 4 || parts[1].isEmpty() || parts[2].isEmpty() || parts[3].isEmpty()) {
                            break;
                        }
                        int centerEnabled = Integer.parseInt(parts[1]);
                        if (centerEnabled != 0) {
                            target.setCenterEnabled(true);
                            target.setCenterDirection(CenterDirection.fromOrdinal(Integer.parseInt(parts[2])));
                            IBlockState cB = parseBlock(parts[3]);
                            target.setCenterState(cB);
                        }
                        break;
                    default:
                        return false;
                }
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        return true;
    }

    public static boolean canUseLayers(String preset, boolean onClient) {
        if (preset == null) {
            preset = "";
        }
        if (preset.equals(PRESET_UW_GARDEN) || preset.equals(PRESET_UW_VOID) || preset.equals(PRESET_UW_MINING)) {
            return true;
        }
        List<FlatLayerInfo> infos = parseLayers(preset);
        if (infos.isEmpty() && !preset.trim().isEmpty()) {
            return false;
        }
        List<String> rawRules = onClient ? PersonalSpaceMod.clientAllowedBlocks : new ArrayList<>(Config.allowedBlocks);
        List<AllowedBlock> rules = AllowedBlockRules.parseAll(rawRules);
        for (FlatLayerInfo info : infos) {
            IBlockState state = info.getLayerMaterial();
            Block block = state.getBlock();
            if (block == Blocks.AIR) {
                continue;
            }
            ResourceLocation location = block.getRegistryName();
            if (location == null) {
                return false;
            }
            String blockName = location.toString();
            int meta = block.getMetaFromState(state);
            AllowedBlock rule = AllowedBlockRules.findByBlockName(rules, blockName);
            if (rule == null || !rule.isMetaAllowed(meta)) {
                return false;
            }
        }
        return true;
    }

    public static boolean canUseBiome(String biome, boolean onClient) {
        if (biome.equalsIgnoreCase("Plains")) {
            return true;
        }
        return onClient ? PersonalSpaceMod.clientAllowedBiomes.contains(biome.toLowerCase())
                : Config.allowedBiomes.contains(biome.toLowerCase());
    }

    /**
     * Doesn't check if the layers are valid, make sure to call canUseLayers on user-provided input
     */
    public void setLayers(String preset) {
        this.layers = parseLayers(preset);
    }

    /**
     * @param name Original UW save folder name
     * @return Dimension config generating a UW-compatible world, and the dimension ID of the original world; or null if
     *         it's not a UW world
     */
    public static MutablePair<DimensionConfig, Integer> fromUtilityWorldsWorld(String name) {
        boolean isMining = name.startsWith("UW_MINING_");
        boolean isGarden = name.startsWith("UW_GARDEN_");
        boolean isVoid = name.startsWith("UW_VOID_");
        if (!(isMining || isGarden || isVoid)) {
            return null;
        }
        String dimIdStr = name.split("_", 3)[2];
        int dimId;
        try {
            dimId = Integer.parseInt(dimIdStr);
        } catch (NumberFormatException nfe) {
            PersonalSpaceMod.LOG.warn("Couldn't parse dimension ID from folder name " + name, nfe);
            return null;
        }
        DimensionConfig cfg = new DimensionConfig();
        cfg.saveDirOverride = name;
        cfg.skyColor = isVoid ? 0x000000 : 0xc0d8ff;
        cfg.starBrightness = isVoid ? 0.0F : 1.0F;
        if (isMining) {
            cfg.setLayers(PRESET_UW_MINING);
        } else if (isGarden) {
            cfg.setLayers(PRESET_UW_GARDEN);
            cfg.generatingVegetation = true;
        } else /* isVoid */ {
            cfg.setLayers(PRESET_UW_VOID);
        }
        return MutablePair.of(cfg, dimId);
    }

    public int getGroundLevel() {
        if (layers.isEmpty()) {
            return 128;
        }
        int y = 0;
        for (FlatLayerInfo info : layers) {
            y += info.getLayerCount();
        }
        return MathHelper.clamp(y, 0, 255);
    }

    public static IBlockState blockFromString(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        return parseBlock(name.trim());
    }

    private String blockstateToString(IBlockState state) {
        Block block = state.getBlock();
        int meta = block.getMetaFromState(state);
        return meta != 0 ? block.getRegistryName() + ":" + meta : block.getRegistryName().toString();
    }

    public void setBoundaryStateA(@Nullable IBlockState boundaryStateA) {
        if (boundaryStateA == null)
            return; //TODO
        Block newState = boundaryStateA.getBlock();
        Block oldState = this.boundaryStateA.getBlock();
        if (newState != oldState && newState.getMetaFromState(boundaryStateA) != oldState.getMetaFromState(this.boundaryStateA)) {
            this.needsSaving = true;
            this.boundaryStateA = boundaryStateA;
        }
    }

    public IBlockState getBoundaryStateA() {
        return boundaryStateA;
    }

    public String getStringBoundaryA() {
        return blockstateToString(boundaryStateA);
    }

    public void setBoundaryStateB(@Nullable IBlockState boundaryStateB) {
        if (boundaryStateB == null)
            return; //TODO
        Block newState = boundaryStateB.getBlock();
        Block oldState = this.boundaryStateB.getBlock();
        if (newState != oldState && newState.getMetaFromState(boundaryStateB) != oldState.getMetaFromState(this.boundaryStateB)) {
            this.needsSaving = true;
            this.boundaryStateB = boundaryStateB;
        }
    }

    public IBlockState getBoundaryStateB() {
        return boundaryStateB;
    }

    public String getStringBoundaryB() {
        return blockstateToString(boundaryStateB);
    }

    public int getBoundaryChunkIntervalX() {
        return boundaryChunkIntervalX;
    }

    public void setBoundaryChunkIntervalX(int boundaryChunkIntervalX) {
        int v = MathHelper.clamp(boundaryChunkIntervalX, 0, 20);
        if (this.boundaryChunkIntervalX != v) {
            this.needsSaving = true;
            this.boundaryChunkIntervalX = v;
        }
    }

    public int getBoundaryChunkIntervalZ() {
        return boundaryChunkIntervalZ;
    }

    public void setBoundaryChunkIntervalZ(int boundaryChunkIntervalZ) {
        int v = MathHelper.clamp(boundaryChunkIntervalZ, 0, 20);
        if (this.boundaryChunkIntervalZ != v) {
            this.needsSaving = true;
            this.boundaryChunkIntervalZ = v;
        }
    }

    public int getGapWidth() {
        return gapWidth;
    }

    public void setGapWidth(int gapWidth) {
        int v = MathHelper.clamp(gapWidth, 0, 5);
        if (this.gapWidth != v) {
            this.needsSaving = true;
            this.gapWidth = v;
        }
    }

    public GapPreset getGapPreset() {
        return gapPreset;
    }

    public void setGapPreset(GapPreset gapPreset) {
        if (this.gapPreset != gapPreset) {
            this.needsSaving = true;
            this.gapPreset = gapPreset;
        }
    }

    public void setGapStateA(@Nullable IBlockState gapStateA) {
        if (gapStateA == null)
            return; //TODO
        Block newState = gapStateA.getBlock();
        Block oldState = this.gapStateA.getBlock();
        if (newState != oldState && newState.getMetaFromState(gapStateA) != oldState.getMetaFromState(this.gapStateA)) {
            this.needsSaving = true;
            this.gapStateA = gapStateA;
        }
    }

    public IBlockState getGapStateA() {
        return gapStateA;
    }

    public String getStringGapA() {
        return blockstateToString(gapStateA);
    }

    public void setGapStateB(@Nullable IBlockState gapStateB) {
        if (gapStateB == null)
            return; //TODO
        Block newState = gapStateB.getBlock();
        Block oldState = this.gapStateB.getBlock();
        if (newState != oldState && newState.getMetaFromState(gapStateB) != oldState.getMetaFromState(this.gapStateB)) {
            this.needsSaving = true;
            this.gapStateB = gapStateB;
        }
    }

    public IBlockState getGapStateB() {
        return gapStateB;
    }

    public String getStringGapB() {
        return blockstateToString(gapStateB);
    }

    public void setGapStateC(@Nullable IBlockState gapStateC) {
        if (gapStateC == null)
            return; //TODO
        Block newState = gapStateC.getBlock();
        Block oldState = this.gapStateC.getBlock();
        if (newState != oldState && newState.getMetaFromState(gapStateC) != oldState.getMetaFromState(this.gapStateC)) {
            this.needsSaving = true;
            this.gapStateC = gapStateC;
        }
    }

    public IBlockState getGapStateC() {
        return gapStateC;
    }

    public String getStringGapC() {
        return blockstateToString(gapStateC);
    }

    public boolean isCenterEnabled() {
        return centerEnabled;
    }

    public void setCenterEnabled(boolean centerEnabled) {
        if (this.centerEnabled != centerEnabled) {
            this.needsSaving = true;
            this.centerEnabled = centerEnabled;
        }
    }

    public CenterDirection getCenterDirection() {
        return centerDirection;
    }

    public void setCenterDirection(CenterDirection centerDirection) {
        if (this.centerDirection != centerDirection) {
            this.needsSaving = true;
            this.centerDirection = centerDirection;
        }
    }

    public void setCenterState(@Nullable IBlockState centerState) {
        if (centerState == null)
            return; //TODO
        Block newState = centerState.getBlock();
        Block oldState = this.centerState.getBlock();
        if (newState != oldState && newState.getMetaFromState(centerState) != oldState.getMetaFromState(this.centerState)) {
            this.needsSaving = true;
            this.centerState = centerState;
        }
    }

    public IBlockState getCenterState() {
        return centerState;
    }

    public String getStringCenter() {
        return blockstateToString(centerState);
    }
}
