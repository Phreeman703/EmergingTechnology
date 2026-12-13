package io.moonman.emergingtechnology.machines.light;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.helpers.PlantHelper;
import io.moonman.emergingtechnology.helpers.machines.IdealGrowthBoosts;
import io.moonman.emergingtechnology.helpers.machines.LightHelper;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Hydroponic Grow Light: powered directly by external energy and grows crops
// below it. It never transfers energy to neighbouring lights.
public class LightBlockEntity extends MachineBlockEntity {

    private final MachineEnergyStorage energy =
        new MachineEnergyStorage(MachineContent.LIGHT_ENERGY_CAPACITY, MachineContent.LIGHT_ENERGY_CAPACITY, MachineContent.LIGHT_ENERGY_CAPACITY);
    private final MachineItemStackHandler items = new MachineItemStackHandler(1);

    private int bulbTypeId = 0;

    // Batch 4 — Grow Light: the bulb slot is a single-item cell (stable
    // getSlotLimit 1) at the stable ONE_SLOT position (17,35).
    public LightBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.LIGHT_BLOCK_ENTITY_TYPE, pos, state);
        this.items.setSlotLimit(0, 1);
        this.items.setValidator(0, LightHelper::isItemStackValidBulb);
    }

    @Override
    public void postConstruct() {
        this.items.setOnChange(this::setChanged);
        this.energy.setOnChange(v -> setChanged());
    }

    @Override
    public MachineItemStackHandler inventory() {
        return items;
    }

    @Override
    public MachineEnergyStorage energyStorage() {
        return energy;
    }

    @Override
    public EnergyView energyCapabilityView() {
        return energy.consumerView();
    }

    // Single bulb slot (the stable ONE_SLOT position).
    @Override
    public int[][] slotLayout() {
        return new int[][] {{0, 17, 35}};
    }

    @Override
    public void cycle() {
        cycle(RandomSource.create());
    }

    public void cycle(RandomSource random) {
        if (level == null) {
            return;
        }

        this.setBulbTypeId(LightHelper.getBulbTypeIdFromStack(getItemStack()));

        this.doPowerUsageProcess(this.bulbTypeId);

        boolean hasPower = this.energy.getStored() > 0;

        if (hasPower) {
            this.doGrowthMultiplierProcess(this.bulbTypeId, random);
        }

        LightBlock.setState(hasPower || LightHelper.isGlowstonePowered(getItemStack()),
            LightHelper.getBulbColourFromBulbId(this.bulbTypeId), level, getBlockPos());
    }

    public void doPowerUsageProcess(int bulbTypeId) {

        // Get modifier for current bulb
        int bulbEnergyModifier = LightHelper.getEnergyUsageModifierForBulbById(bulbTypeId);

        // Calculate energy required
        int energyRequired = MachineConfig.growlightEnergyBaseUsage() * bulbEnergyModifier;

        if (this.energy.getStored() >= energyRequired) {
            // If enough energy, extract it
            this.energy.extract(energyRequired, false);
        } else {
            // Otherwise empty all the power from the light.
            this.energy.extract(this.energy.getStored(), false);
        }
    }

    public void doGrowthMultiplierProcess(int bulbTypeId) {
        doGrowthMultiplierProcess(bulbTypeId, RandomSource.create());
    }

    public void doGrowthMultiplierProcess(int bulbTypeId, RandomSource random) {

        // Get growth probability from bulb type
        int growthProbabilityThreshold = LightHelper.getGrowthProbabilityForBulbById(bulbTypeId);

        // How many blocks below the light does the light reach?
        int blocksBelow = MachineConfig.growlightLightBlockRange();

        for (int i = 1; i < blocksBelow + 1; i++) {

            BlockPos position = getBlockPos().offset(0, -i, 0);
            BlockState blockStateBelow = level.getBlockState(position);

            // If it's a plant: boost, dropoff, one growth roll, done.
            if (PlantHelper.isPlantBlock(blockStateBelow)) {

                // Crop-specific ideal boost of this bulb (1.12: getSpecificPlant
                // GrowthBoostForId). The generic bulb modifier is ALREADY the base
                // threshold from getGrowthProbabilityForBulb() above - adding it
                // again here doubled the light's growth roll (beta.74 fix).
                String plantNameBelow = PlantHelper.getPlantRegistryName(blockStateBelow);

                int growthProbabilityBoostModifier =
                    IdealGrowthBoosts.forBulb(bulbTypeId, plantNameBelow);

                growthProbabilityThreshold += growthProbabilityBoostModifier;

                // If light dropoff set in config, calculate the penalty
                int dropoff = MachineConfig.growlightLightBlockRangeDropoff();
                int growthProbabilityDropoffPenalty = 0;

                if (dropoff > 0) {
                    growthProbabilityDropoffPenalty = dropoff * i;
                }

                growthProbabilityThreshold -= growthProbabilityDropoffPenalty;

                // If growth is impossible, exit
                if (growthProbabilityThreshold <= 0) {
                    break;
                }

                this.rollForGrow(blockStateBelow, position, growthProbabilityThreshold, random);

                break;
            } else if (blockStateBelow.isAir()) {
                continue;
            } else {
                break;
            }
        }
    }

    public boolean rollForGrow(BlockState blockState, BlockPos pos, int growthProbability) {
        return rollForGrow(blockState, pos, growthProbability, RandomSource.create());
    }

    public boolean rollForGrow(BlockState blockState, BlockPos pos, int growthProbability, RandomSource randomSource) {

        int random = randomSource.nextInt(101);

        if (random < growthProbability) {
            if (blockState.isAir()) {
                return false;
            }
            return PlantHelper.forceGrowthTick(level, blockState, pos, randomSource);
        }

        return false;
    }

    public boolean isGlowstonePowered() {
        return LightHelper.isGlowstonePowered(getItemStack());
    }

    public int getGrowthProbabilityForBulb() {
        return LightHelper.getGrowthProbabilityForBulbById(this.getBulbTypeId());
    }

    private void setBulbTypeId(int id) {
        this.bulbTypeId = id;
    }

    public int getBulbTypeId() {
        return this.bulbTypeId;
    }

    public ItemStack getItemStack() {
        return this.items.getStackInSlot(0);
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> energy.getStored();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            default -> 0;
        };
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(NbtKeys.KEY_BULB_TYPE_ID, this.getBulbTypeId());
        MachineBlockEntity.saveInventoryItems(output, items);
        CompoundTag tag = new CompoundTag();
        tag.putInt(NbtKeys.KEY_ENERGY, energy.getStored());
        tag.putInt(NbtKeys.KEY_CAPACITY, energy.getCapacity());
        tag.putInt(NbtKeys.KEY_MAX_RECEIVE, energy.getMaxReceive());
        tag.putInt(NbtKeys.KEY_MAX_EXTRACT, energy.getMaxExtract());
        output.store(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC, tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        setBulbTypeId(input.getIntOr(NbtKeys.KEY_BULB_TYPE_ID, 0));
        MachineBlockEntity.loadInventoryItems(input, items);
        var energyTag = input.read(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC);
        if (energyTag.isPresent()) {
            energy.setStored(energyTag.get().getIntOr(NbtKeys.KEY_ENERGY, 0));
        }
    }

    // The energy network walk (generator/battery pushes) calls this on the
    // neighbouring MachineBlockEntity directly; without it the grow light
    // accepted 0 from in-mod pushes while the platform caps kept working.
    @Override
    public int receiveNetworkedEnergy(int amount) {
        return energy.receive(amount, false);
    }

}
