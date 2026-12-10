package me.steinborn.krypton.mixin.shared.network.pipeline.compression;

import com.velocitypowered.natives.compression.VelocityCompressor;
import com.velocitypowered.natives.util.Natives;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import me.steinborn.krypton.mod.shared.misc.KryptonPipelineEvent;
import me.steinborn.krypton.mod.shared.network.compression.MinecraftCompressDecoder;
import me.steinborn.krypton.mod.shared.network.compression.MinecraftCompressEncoder;
import net.minecraft.network.CompressionDecoder;
import net.minecraft.network.CompressionEncoder;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public class ConnectionMixin {
    @Shadow
    private Channel channel;

    @Inject(method = "setupInboundCompression", at = @At("HEAD"), cancellable = true)
    public void setupInboundCompression$replace(final int threshold, final boolean validateDecompressed, final CallbackInfo ci) {
        ChannelHandler existingVelocityDecompressor = this.channel.pipeline().get("decompress");
        if (existingVelocityDecompressor instanceof MinecraftCompressDecoder compressionDecoder) {
            compressionDecoder.setThreshold(threshold, validateDecompressed);
            this.channel.pipeline().fireUserEventTriggered(KryptonPipelineEvent.COMPRESSION_THRESHOLD_UPDATED);
        } else {
            if (isKryptonOrVanillaDecompressor(this.channel.pipeline().get("decompress"))) {
                this.channel.pipeline().remove("decompress");
            }
            VelocityCompressor compressor = Natives.compress.get().create(4);
            MinecraftCompressDecoder decoder = new MinecraftCompressDecoder(threshold, validateDecompressed, compressor);
            this.channel.pipeline().addAfter("splitter", "decompress", decoder);
        }
        ci.cancel();
    }

    @Inject(method = "setupOutboundCompression", at = @At("HEAD"), cancellable = true)
    public void setupOutboundCompression$replace(final int threshold, final CallbackInfo ci) {
        ChannelHandler existingVelocityCompressor = this.channel.pipeline().get("compress");
        if (existingVelocityCompressor instanceof MinecraftCompressEncoder compressionEncoder) {
            compressionEncoder.setThreshold(threshold);
            this.channel.pipeline().fireUserEventTriggered(KryptonPipelineEvent.COMPRESSION_THRESHOLD_UPDATED);
        } else {
            if (isKryptonOrVanillaCompressor(this.channel.pipeline().get("compress"))) {
                this.channel.pipeline().remove("compress");
            }
            VelocityCompressor compressor = Natives.compress.get().create(4);
            MinecraftCompressEncoder encoder = new MinecraftCompressEncoder(threshold, compressor);
            this.channel.pipeline().addAfter("prepender", "compress", encoder);
        }
        ci.cancel();
    }

    @Inject(method = "setupCompression", at = @At("RETURN"))
    public void setupCompression$injectDisableEvent(int compressionThreshold, boolean validate, CallbackInfo ci) {
        if (compressionThreshold < 0) {
            this.channel.pipeline().fireUserEventTriggered(KryptonPipelineEvent.COMPRESSION_DISABLED);
        }
    }

    private static boolean isKryptonOrVanillaDecompressor(Object o) {
        return o instanceof CompressionDecoder || o instanceof MinecraftCompressDecoder;
    }

    private static boolean isKryptonOrVanillaCompressor(Object o) {
        return o instanceof CompressionEncoder || o instanceof MinecraftCompressEncoder;
    }
}
