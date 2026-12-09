package me.steinborn.krypton.mixin.shared.network.pipeline.compression;

import com.velocitypowered.natives.util.Natives;
import io.netty.channel.Channel;
import me.steinborn.krypton.mod.shared.misc.KryptonPipelineEvent;
import me.steinborn.krypton.mod.shared.network.compression.MinecraftCompressDecoder;
import me.steinborn.krypton.mod.shared.network.compression.MinecraftCompressEncoder;
import net.minecraft.network.CompressionDecoder;
import net.minecraft.network.CompressionEncoder;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Since 26.4, vanilla enables compression per direction: the server through setupCompression (which calls both
// setupInboundCompression and setupOutboundCompression), the client by calling the two directly at different times.
// We replace the per-direction methods so both sides get Krypton's handlers, and only handle disabling here.
@Mixin(Connection.class)
public class ConnectionMixin {
    @Shadow
    private Channel channel;

    @Inject(method = "setupCompression", at = @At("HEAD"), cancellable = true)
    public void setupCompression(int compressionThreshold, boolean validate, CallbackInfo ci) {
        if (compressionThreshold >= 0) {
            return; // vanilla calls setupInboundCompression and setupOutboundCompression, handled below
        }
        if (isKryptonOrVanillaDecompressor(this.channel.pipeline().get("decompress"))) {
            this.channel.pipeline().remove("decompress");
        }
        if (isKryptonOrVanillaCompressor(this.channel.pipeline().get("compress"))) {
            this.channel.pipeline().remove("compress");
        }

        this.channel.pipeline().fireUserEventTriggered(KryptonPipelineEvent.COMPRESSION_DISABLED);
        ci.cancel();
    }

    @Inject(method = "setupInboundCompression", at = @At("HEAD"), cancellable = true)
    public void setupInboundCompression(int compressionThreshold, boolean validate, CallbackInfo ci) {
        if (this.channel.pipeline().get("decompress") instanceof MinecraftCompressDecoder decoder) {
            decoder.setThreshold(compressionThreshold, validate);
            krypton$fireWhenBothPresent(KryptonPipelineEvent.COMPRESSION_THRESHOLD_UPDATED);
        } else {
            // Anchor to the frame codecs like vanilla: "decoder" may be swapped for "inbound_config" at this point.
            this.channel.pipeline().addAfter("splitter", "decompress",
                    new MinecraftCompressDecoder(compressionThreshold, validate, Natives.compress.get().create(4)));
            krypton$fireWhenBothPresent(KryptonPipelineEvent.COMPRESSION_ENABLED);
        }
        ci.cancel();
    }

    @Inject(method = "setupOutboundCompression", at = @At("HEAD"), cancellable = true)
    public void setupOutboundCompression(int compressionThreshold, CallbackInfo ci) {
        if (this.channel.pipeline().get("compress") instanceof MinecraftCompressEncoder encoder) {
            encoder.setThreshold(compressionThreshold);
            krypton$fireWhenBothPresent(KryptonPipelineEvent.COMPRESSION_THRESHOLD_UPDATED);
        } else {
            this.channel.pipeline().addAfter("prepender", "compress",
                    new MinecraftCompressEncoder(compressionThreshold, Natives.compress.get().create(4)));
            krypton$fireWhenBothPresent(KryptonPipelineEvent.COMPRESSION_ENABLED);
        }
        ci.cancel();
    }

    // Listeners have always seen these events with both handlers in place; keep that now that they arrive one by one.
    @Unique
    private void krypton$fireWhenBothPresent(KryptonPipelineEvent event) {
        if (this.channel.pipeline().get("decompress") instanceof MinecraftCompressDecoder
                && this.channel.pipeline().get("compress") instanceof MinecraftCompressEncoder) {
            this.channel.pipeline().fireUserEventTriggered(event);
        }
    }

    private static boolean isKryptonOrVanillaDecompressor(Object o) {
        return o instanceof CompressionDecoder || o instanceof MinecraftCompressDecoder;
    }

    private static boolean isKryptonOrVanillaCompressor(Object o) {
        return o instanceof CompressionEncoder || o instanceof MinecraftCompressEncoder;
    }
}
