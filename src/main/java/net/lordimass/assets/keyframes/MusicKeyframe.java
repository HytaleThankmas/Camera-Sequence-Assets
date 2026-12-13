package net.lordimass.assets.keyframes;

import com.hypixel.hytale.assetstore.map.AssetMapWithIndexes;
import com.hypixel.hytale.builtin.audio.components.ForcedMusicTracker;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.asset.type.musiccontainer.config.MusicContainer;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import javax.annotation.Nonnull;
import java.util.HashSet;

public class MusicKeyframe extends GlobalKeyframe {
    @Nonnull
    public static final BuilderCodec<@NotNull MusicKeyframe> CODEC = BuilderCodec
        .builder(MusicKeyframe.class, MusicKeyframe::new, GlobalKeyframe.ABSTRACT_CODEC)
        .documentation("Force play a music track.")
        .appendInherited(new KeyedCodec<>("MusicContainer", Codec.STRING),
            (c, v) -> c.music = v,
            MusicKeyframe::getMusic,
            (a, b) -> a.music = b.music
        )
        .addValidatorLate(MusicContainer.VALIDATOR_CACHE.getValidator()::late)
        .documentation("The music container to play.")
        .add()
        .build();

    @Getter @Nullable private String music;

    @Override
    public void run(SequenceContext context, @Nullable Runnable onCompletion) {
        var index = music != null
            ? MusicContainer.getAssetMap().getIndex(music)
            : MusicContainer.EMPTY_ID;
        if (index == AssetMapWithIndexes.NOT_FOUND) {
            index = MusicContainer.EMPTY_ID;
        }

        var targets = new HashSet<PlayerRef>();
        if (context.targetPlayer() != null) targets.add(context.targetPlayer());
        else targets.addAll(context.world().getPlayerRefs());
        for (PlayerRef target : targets) {
            var ref = target.getReference();
            if (ref == null || !ref.isValid()) continue;
            var store = ref.getStore();
            var forcedMusic = store.ensureAndGetComponent(ref, ForcedMusicTracker.getComponentType());
            forcedMusic.setCurrentContainerIndex(index);
        }

        if (onCompletion != null) onCompletion.run();
    }
}
