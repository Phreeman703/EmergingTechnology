package io.moonman.emergingtechnology.machines.speaker;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.helpers.machines.SpeakerHelper;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Smart Speaker: reacts to chat commands (chat integration arrives with the
 * chat-hooks pass — the machine itself is a silent block for now, 1:1 with
 * the stable port). Ported from the 1.12.2 original (OpenComputers dropped).
 */
public class SpeakerBlockEntity extends MachineBlockEntity {

    public String speakerName = "Speaker";

    public SpeakerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        speakerName = UUID.randomUUID().toString();
    }

    // Platform factory signature (BlockPos, BlockState); the shared type is
    // assigned by the platform registration before any block entity exists.
    public SpeakerBlockEntity(BlockPos pos, BlockState state) {
        this(MachineContent.SPEAKER_BLOCK_ENTITY_TYPE, pos, state);
    }

    @Override
    public void cycle() {

    }

    public void handleCommand(int commandId) {
        SpeakerHelper.handleCommand(this.speakerName, commandId,
            level != null && level.getServer() != null ? level.getServer() : null);
    }

    public boolean getIsPowered() {
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString(NbtKeys.KEY_SPEAKER_NAME, speakerName);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        speakerName = input.getStringOr(NbtKeys.KEY_SPEAKER_NAME, speakerName);
    }
}
