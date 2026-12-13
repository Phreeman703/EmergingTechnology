package io.moonman.emergingtechnology.machines.hydroponic;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.PlantHelper;
import io.moonman.emergingtechnology.helpers.machines.HydroponicHelper;
import io.moonman.emergingtechnology.helpers.machines.IdealGrowthBoosts;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.MachineBlock;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.machines.light.LightBlock;
import io.moonman.emergingtechnology.machines.light.LightBlockEntity;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Hydroponic Grow Bed: a single bed holding a growth medium item, growing the
 * plant above it. Beds chain water to the neighbour they face; a Grow Light
 * above speeds growth up. Ported from the 1.12.2 HydroponicTileEntity
 * (OpenComputers and the TESR medium overlay dropped — render is polish).
 */
public class HydroponicBlockEntity extends MachineBlockEntity {

    private final MachineFluidTank water = new MachineFluidTank(MachineContent.HYDROPONIC_FLUID_CAPACITY);
    private final MachineEnergyStorage energy = new MachineEnergyStorage(
        MachineContent.HYDROPONIC_ENERGY_CAPACITY, MachineContent.HYDROPONIC_ENERGY_CAPACITY, MachineContent.HYDROPONIC_ENERGY_CAPACITY);
    private final MachineItemStackHandler items = new MachineItemStackHandler(1);

    private int mediumId = 0;

    public HydroponicBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        // Tank accepts exactly the ModFluidProvider registry (1:1 fluidExists):
        // water, lava (nether wart boost) and the mod's nutrient fluid.
        this.water.setAllowedFluids(Set.of(
            ModFluidIds.WATER,
            ModFluidIds.LAVA,
            ModFluidIds.NUTRIENT));
        this.items.setSlotLimit(0, 1);
        this.items.setValidator(0, HydroponicHelper::isItemStackValid);
        // markDirtyClient (not just setChanged): the medium item must reach the
        // client tile right away — the content renderer draws it from the
        // synced state (water already sends the update through its own hook).
    }

    @Override
    public void postConstruct() {
        this.items.setOnChange(this::markDirtyClient);
        this.energy.setOnChange(stored -> setChanged());
        this.water.setOnChange(storedMb -> markDirtyClient());
    }

    // Platform factory signature (BlockPos, BlockState); the shared type is
    // assigned by the platform registration before any block entity exists.
    public HydroponicBlockEntity(BlockPos pos, BlockState state) {
        this(MachineContent.HYDROPONIC_BLOCK_ENTITY_TYPE, pos, state);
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

    @Override
    public MachineFluidTank[] fluidTanks() {
        return new MachineFluidTank[] {water};
    }

    @Override
    public int externalFillTankIndex() {
        return 0;
    }

    @Override
    public int externalDrainTankIndex() {
        return 0;
    }

    // Single medium slot: input only cell at the stable ONE_SLOT position.
    @Override
    public int[][] slotLayout() {
        return new int[][] {{0, 17, 35}};
    }

    @Override
    public void cycle() {
        cycle(level == null ? RandomSource.create() : level.getRandom());
    }

    public void cycle(RandomSource random) {
        if (level == null) {
            return;
        }

        setMediumId(getGrowthMediumId());

        // Do all the plant growth work and let us know how it went
        boolean growSucceeded = doGrowthMultiplierProcess(random);

        if (growSucceeded) {
            doMediumDestroyProcess(random);
        }

        // If beds require power to pump
        if (MachineConfig.growBedsRequireEnergy()) {
            boolean enoughPower = doPowerUsageProcess();

            // Check power before pumping
            if (enoughPower) {
                doWaterUsageProcess(growSucceeded);
            }

        } else {
            doWaterUsageProcess(growSucceeded);
        }
    }

    public boolean doPowerUsageProcess() {

        // 1.12 honoured growBedsRequireEnergy (default false: beds are
        // energy-free unless the config enables the drain).
        int energyRequired = MachineConfig.growBedsRequireEnergy()
            ? MachineConfig.growBedsEnergyUsePerCycle()
            : 0;

        if (energy.getStored() >= energyRequired) {
            energy.extract(energyRequired, false);
            return true;
        }

        return false;
    }


    public void doWaterUsageProcess(boolean growSucceeded) {

        if (water.isEmpty()) {
            return;
        }

        int waterFluidUse = HydroponicHelper.getFluidUseForMedium(getGrowthMediumId());

        int fluidUsage = growSucceeded ? waterFluidUse : 0;

        // Drain water
        water.drain(MachineConfig.growBedWaterUsePerCycle() * fluidUsage, false);

        // If enough water to transfer...
        if (water.getStoredMb() >= MachineConfig.growBedWaterTransferRate()) {

            // Get the direction this grow bed is facing
            Direction facing = level.getBlockState(getBlockPos()).getValue(MachineBlock.FACING);

            // Get neighbour based on facing vector
            var neighbour = level.getBlockEntity(getBlockPos().relative(facing));

            // Is neighbour a grow bed?
            if (neighbour instanceof HydroponicBlockEntity targetTileEntity) {

                // Fill the neighbour grow bed from this grow bed
                int filled = targetTileEntity.water.fill(water.getFluidId(),
                    MachineConfig.growBedWaterTransferRate(), false);

                if (filled > 0) {
                    // Drain self from amount
                    water.drain(filled, false);
                }
            }
        }
    }

    public boolean doGrowthMultiplierProcess() {
        return doGrowthMultiplierProcess(level.getRandom());
    }

    public boolean doGrowthMultiplierProcess(RandomSource random) {

        // Get blockstate of whatever is on top of block
        BlockPos abovePos = getBlockPos().above();
        BlockState aboveBlockState = level.getBlockState(abovePos);

        // Get the block
        var aboveBlock = aboveBlockState.getBlock();

        // Get internal growth medium
        ItemStack growthMedium = getItemStack();

        // Get threshold from medium
        int growthProbabilityThreshold = HydroponicHelper.getGrowthProbabilityForMedium(growthMedium);

        // If it ain't a plant, we ain't interested (bonemeal-growable blocks
        // plus the age-state plants: sugar cane, nether wart, cactus).
        if (!PlantHelper.isPlantBlock(aboveBlockState)) {
            return false;
        }

        // If this medium works especially well in this fluid, we can give it a little boost
        String abovePlantName = PlantHelper.getPlantRegistryName(aboveBlockState);

        int growthProbabilityBoostModifierFromFluid = HydroponicHelper
            .getSpecificPlantGrowthBoostForFluidId(getFluidId(), abovePlantName);
        int growthMultiplierFromFluid = HydroponicHelper.getGrowthProbabilityForFluid(getFluidId());

        // If no boost, just add regular growth modifier.
        if (growthProbabilityBoostModifierFromFluid == 0) {
            growthProbabilityThreshold += growthMultiplierFromFluid;
        } else {
            growthProbabilityThreshold += growthProbabilityBoostModifierFromFluid;
        }

        // If this medium works especially well on this plant, we can give it a little boost
        int growthProbabilityBoostModifier = HydroponicHelper.getSpecificPlantGrowthBoostForId(mediumId, abovePlantName);

        growthProbabilityThreshold += growthProbabilityBoostModifier;

        // Light above speeds things up too
        growthProbabilityThreshold += getTotalGrowthFromAdjacentLight(abovePlantName);

        // If impossible, skidaddle
        if (growthProbabilityThreshold == 0) {
            return false;
        }

        // Only crops and plantables grow. The stable gate was
        // CropBlock || IPlantable; the common equivalent is the bonemeal
        // contract plus the age-state plants (sugar cane, nether wart,
        // cactus) — both paths end in forceGrowthTick, which grows the
        // bonemeal blocks directly and the age plants through their natural
        // random tick.
        if (aboveBlock instanceof BonemealableBlock
            || PlantHelper.hasAgeProperty(aboveBlockState)) {
            return rollForGrow(aboveBlockState, abovePos, growthProbabilityThreshold, random);
        }

        return false;
    }

    public void doMediumDestroyProcess() {
        doMediumDestroyProcess(level.getRandom());
    }

    public void doMediumDestroyProcess(RandomSource randomSource) {

        ItemStack growthMedium = getItemStack();

        if (growthMedium.isEmpty()) {
            return;
        }

        if (!MachineConfig.growBedDestroyMedia()) {
            return;
        }

        int destroyProbability = HydroponicHelper.getDestroyProbabilityForMedium(growthMedium);

        if (destroyProbability == 0) {
            return;
        }

        int random = randomSource.nextInt(1001);

        if (random < destroyProbability) {
            items.extract(0, 1, false);
        }
    }

    public boolean rollForGrow(BlockState blockState, BlockPos abovePos, int growthProbability) {
        return rollForGrow(blockState, abovePos, growthProbability, level.getRandom());
    }

    public boolean rollForGrow(BlockState blockState, BlockPos abovePos, int growthProbability, RandomSource randomSource) {

        int random = randomSource.nextInt(101);

        if (random < growthProbability) {
            return PlantHelper.forceGrowthTick(level, blockState, abovePos, randomSource);
        }

        return false;
    }

    public int getTotalGrowthFromAdjacentLight(String plantName) {

        for (int i = 1; i < MachineConfig.growlightLightBlockRange(); i++) {

            BlockPos pos = getBlockPos().above(i + 1);

            BlockState aboveState = level.getBlockState(pos);

            if (aboveState.getBlock() instanceof LightBlock) {
                if (level.getBlockEntity(pos) instanceof LightBlockEntity lightTile) {
                    int lightGrowthModifier = lightTile.getGrowthProbabilityForBulb();
                    // Bulb x crop ideal boost table (1:1 with the 1.12
                    // lightBoostModifier), see IdealGrowthBoosts.
                    int lightBoostModifier = IdealGrowthBoosts.forBulb(lightTile.getBulbTypeId(), plantName);
                    return lightGrowthModifier + lightBoostModifier;
                }
            } else if (aboveState.isAir() || PlantHelper.isPlantBlock(aboveState)) {
                continue;
            } else {
                return 0;
            }
        }

        return 0;
    }

    public int getGrowthMediumId() {
        return HydroponicHelper.getGrowthMediaIdFromStack(getItemStack());
    }

    public ItemStack getItemStack() {
        return items.getStackInSlot(0);
    }

    public Identifier getFluidId() {
        return water.getFluidId();
    }

    public int getWater() {
        return water.getStoredMb();
    }

    public int getEnergy() {
        return energy.getStored();
    }

    private void setMediumId(int id) {
        this.mediumId = id;
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> getEnergy();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            case FIELD_FLUID -> getWater();
            case FIELD_MAX_FLUID -> water.getCapacityMb();
            // Growth panel values (same factors the growth roll uses): the
            // plant above the bed decides the ideal boosts, so they are
            // computed here on the server — the client menu has no block
            // entity and the neighbouring grow light's bulb is not synced
            // to it either.
            case FIELD_GROWTH_MEDIUM -> HydroponicHelper.getGrowthProbabilityForMedium(getItemStack());
            case FIELD_GROWTH_FLUID -> HydroponicHelper.getGrowthProbabilityForFluid(getFluidId());
            case FIELD_BOOST_MEDIUM -> HydroponicHelper.getSpecificPlantGrowthBoostForId(getGrowthMediumId(),
                plantNameAbove());
            case FIELD_BOOST_FLUID -> HydroponicHelper.getSpecificPlantGrowthBoostForFluidId(getFluidId(),
                plantNameAbove());
            case FIELD_GROWTH_LIGHT -> level == null ? 0 : getTotalGrowthFromAdjacentLight(plantNameAbove());
            default -> 0;
        };
    }

    // Registry path of the plant sitting above the bed ("nothing" for air —
    // matches no ideal-boost table entry). The stable helper inspected
    // position.above() itself.
    private String plantNameAbove() {
        return level == null ? "nothing" : PlantHelper.getPlantRegistryName(level.getBlockState(getBlockPos().above()));
    }

    // Stable save shape: GuiMedium + Inventory + FluidHandler + EnergyHandler
    // (worlds saved by the stable port keep loading).
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(NbtKeys.KEY_GUI_MEDIUM, mediumId);
        MachineBlockEntity.saveInventoryItems(output, items);
        CompoundTag fluidTag = new CompoundTag();
        if (!water.isEmpty() && water.getFluidId() != null) {
            fluidTag.putString(NbtKeys.KEY_FLUID_NAME, water.getFluidId().toString());
            fluidTag.putInt(NbtKeys.KEY_AMOUNT, water.getStoredMb());
        }
        output.store(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC, fluidTag);
        CompoundTag energyTag = new CompoundTag();
        energyTag.putInt(NbtKeys.KEY_ENERGY, energy.getStored());
        energyTag.putInt(NbtKeys.KEY_CAPACITY, energy.getCapacity());
        energyTag.putInt(NbtKeys.KEY_MAX_RECEIVE, energy.getMaxReceive());
        energyTag.putInt(NbtKeys.KEY_MAX_EXTRACT, energy.getMaxExtract());
        output.store(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC, energyTag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        setMediumId(input.getIntOr(NbtKeys.KEY_GUI_MEDIUM, 0));
        MachineBlockEntity.loadInventoryItems(input, items);
        input.read(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC).ifPresent(tag -> {
            String fluidName = tag.getStringOr(NbtKeys.KEY_FLUID_NAME, "");
            int amount = tag.getIntOr(NbtKeys.KEY_AMOUNT, 0);
            if (!water.isEmpty()) {
                water.drain(water.getStoredMb(), false);
            }
            if (!fluidName.isEmpty() && amount > 0) {
                water.fill(Identifier.parse(fluidName), Math.min(amount, water.getCapacityMb()), false);
            }
        });
        var energyTag = input.read(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC);
        if (energyTag.isPresent()) {
            energy.setStored(energyTag.get().getIntOr(NbtKeys.KEY_ENERGY, 0));
        }
    }

    // The energy network walk (generator/battery pushes) calls this on the
    // neighbouring MachineBlockEntity directly; without it the bed accepted 0
    // from in-mod pushes while the platform caps kept working.
    @Override
    public int receiveNetworkedEnergy(int amount) {
        return energy.receive(amount, false);
    }

}
