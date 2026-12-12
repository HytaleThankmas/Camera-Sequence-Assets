package net.lordimass.utils;

import com.hypixel.hytale.protocol.packets.voice.VoiceCodec;
import com.hypixel.hytale.protocol.packets.voice.VoiceConfig;
import com.hypixel.hytale.server.core.modules.voice.VoiceModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;

public class VoiceUtils {
    public static void disableVoice(PlayerRef playerRef) {
        var voice = VoiceModule.get();
        var config = new VoiceConfig();
        config.voiceEnabled = false;
        config.codec = VoiceCodec.Opus;
        config.sampleRate = 48000;
        config.channels = 1;
        config.maxHearingDistance = voice.getMaxHearingDistance();
        config.referenceDistance = voice.getReferenceDistance();
        config.supportsVoiceStream = true;
        config.maxPacketsPerSecond = (byte) voice.getMaxPacketsPerSecond();
        playerRef.getPacketHandler().writeNoCache(config);
    }

    public static void enableVoice(PlayerRef playerRef) {
        VoiceModule.get().getVoiceRouter().sendVoiceConfig(playerRef);
    }
}
