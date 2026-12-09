package net.lordimass.command;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.FlagArg;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.arguments.types.AssetArgumentType;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractTargetPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.melodic.thankmasnet.ThankmasNet;
import net.lordimass.assets.keyframes.SequenceKeyframe;
import net.lordimass.assets.sequences.SequenceAsset;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

public class SequenceCommand extends AbstractTargetPlayerCommand {
    private static final String BUS_TOPIC = "camerasequence.play";

    public record PlaySequenceEvent(String sequenceId, @Nullable Integer frame) {}

    final RequiredArg<SequenceAsset> sequenceArg = withRequiredArg("sequence", "The ID of the sequence asset to play back",
        new AssetArgumentType<>("SequenceAsset", SequenceAsset.class,
            "Sequence Asset"));
    final OptionalArg<Integer> keyFrameArg = withOptionalArg("Keyframe", "Keyframe to jump to", ArgTypes.INTEGER);
    final FlagArg globalArg = withFlagArg("Global", "Whether to play this sequence globally, or just to the target player.");

    public SequenceCommand() {
        super("sequence", "Play back a camera sequence asset.");
        this.addAliases("cinematic", "camerasequence");

        addSubCommand(new NewCommand());
        addSubCommand(new RemoveCommand());
    }

    public static void registerBusHandler() {
        ThankmasNet.get().core().bus().subscribe(BUS_TOPIC, PlaySequenceEvent.class, event -> {
            var originalSeq = SequenceAsset.getAssetMap().getAsset(event.sequenceId());
            if (originalSeq == null) return;

            for (World world : Universe.get().getWorlds().values()) {
                if (world.getPlayerCount() <= 0) continue;
                var seq = sliceFromFrame(originalSeq.clone(), event.frame());
                if (seq == null) return;
                world.execute(() -> seq.play(world, null, null));
            }
        });
    }

    @Override
    protected void execute(@Nonnull CommandContext commandContext, @Nullable Ref<EntityStore> sourceRef,
            @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef,
            @Nonnull World world, @Nonnull Store<EntityStore> store) {

        var originalSeq = sequenceArg.get(commandContext);
        if (originalSeq == null) {
            commandContext.sendMessage(Message.raw("Couldn't find sequence").color(Color.RED));
            return;
        }

        var frame = keyFrameArg.get(commandContext);
        if (frame != null) {
            var frames = originalSeq.getKeyframes();
            if (frame < 0 || frame >= frames.length) {
                commandContext.sendMessage(
                    Message.raw("Frame " + frame + " is out of range! Max is " + frames.length).color(Color.RED));
                return;
            }
        }

        if (Boolean.TRUE.equals(globalArg.get(commandContext))) {
            commandContext.sendMessage(
                Message.raw("Playing sequence '" + originalSeq.getId() + "' globally across all servers.")
                    .color(Color.GREEN));
            ThankmasNet.get().core().bus().publish(BUS_TOPIC, new PlaySequenceEvent(originalSeq.getId(), frame));
            return;
        }

        var seq = sliceFromFrame(originalSeq.clone(), frame);
        if (seq == null) return;

        commandContext.sendMessage(Message.raw(
            frame != null
                ? "Playing sequence '" + originalSeq.getId() + "' from frame " + frame + " to player."
                : "Playing sequence '" + originalSeq.getId() + "' to player."
        ));

        Runnable onComplete = () -> commandContext.sendMessage(Message.raw("Sequence completed").color(Color.GREEN));
        seq.play(world, playerRef, onComplete);
    }

    @Nullable
    private static SequenceAsset sliceFromFrame(@Nonnull SequenceAsset seq, @Nullable Integer frame) {
        if (frame == null) return seq;
        var frames = seq.getKeyframes();
        if (frame < 0 || frame >= frames.length) return null;
        SequenceKeyframe[] reorderedFrames = new SequenceKeyframe[frames.length - frame];
        System.arraycopy(frames, frame, reorderedFrames, 0, reorderedFrames.length);
        seq.setKeyframes(reorderedFrames);
        return seq;
    }
}
