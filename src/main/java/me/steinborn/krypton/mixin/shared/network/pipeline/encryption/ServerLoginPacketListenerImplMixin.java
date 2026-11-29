package me.steinborn.krypton.mixin.shared.network.pipeline.encryption;

import me.steinborn.krypton.mod.shared.network.ClientConnectionEncryptionExtension;
import net.minecraft.network.Connection;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import net.minecraft.util.crypto.SessionKeys;
import net.minecraft.util.crypto.StreamCryptoUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import java.security.GeneralSecurityException;

@Mixin(ServerLoginPacketListenerImpl.class)
public class ServerLoginPacketListenerImplMixin {
    @Shadow @Final Connection connection;

    @Inject(method = "applyConnectionOptions", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;setEncryptionKey(Ljavax/crypto/Cipher;Ljavax/crypto/Cipher;)V"), locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true)
    public void applyConnectionOptions$useKryptonEncryption(
            byte options,
            CallbackInfo ci,
            SessionKeys keys,
            SecretKey inboundKey,
            SecretKey outboundKey,
            StreamCryptoUtils.IVPair ivs,
            Cipher _unusedDecryptCipher,
            Cipher _unusedEncryptCipher
    ) throws GeneralSecurityException {
        // The `ClientConnectionEncryptionExtension` implementation in `ConnectionMixin` will replace
        // the pipeline handler vanilla just installed with Velocity's own.
        ((ClientConnectionEncryptionExtension) this.connection).setupEncryption(inboundKey, outboundKey, ivs);
        ci.cancel();
    }
}
