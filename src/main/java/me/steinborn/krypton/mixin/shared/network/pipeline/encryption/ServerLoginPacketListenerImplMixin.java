package me.steinborn.krypton.mixin.shared.network.pipeline.encryption;

import com.llamalad7.mixinextras.sugar.Local;
import me.steinborn.krypton.mod.shared.network.ClientConnectionEncryptionExtension;
import net.minecraft.network.Connection;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import net.minecraft.util.crypto.StreamCryptoUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.crypto.SecretKey;
import java.security.GeneralSecurityException;

@Mixin(ServerLoginPacketListenerImpl.class)
public class ServerLoginPacketListenerImplMixin {
    @Shadow @Final Connection connection;

    @Inject(method = "applyConnectionOptions", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;setEncryptionKey(Ljavax/crypto/Cipher;Ljavax/crypto/Cipher;)V", shift = At.Shift.AFTER))
    public void applyOptions$replaceMinecraftEncryptionPipeline(byte options, CallbackInfo ci,
                                                                @Local(ordinal = 0) SecretKey inboundKey,
                                                                @Local(ordinal = 1) SecretKey outboundKey,
                                                                @Local StreamCryptoUtils.IVPair ivs) throws GeneralSecurityException {
        // The `ClientConnectionEncryptionExtension` implementation in `ConnectionMixin` will replace
        // the pipeline handler vanilla just installed with Velocity's own.
        ((ClientConnectionEncryptionExtension) this.connection).setupEncryption(
                inboundKey, ivs.clientToServer().getIV(), outboundKey, ivs.serverToClient().getIV());
    }
}
