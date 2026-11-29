package me.steinborn.krypton.mod.shared.network;

import net.minecraft.util.crypto.StreamCryptoUtils;

import javax.crypto.SecretKey;
import java.security.GeneralSecurityException;

public interface ClientConnectionEncryptionExtension {
    void setupEncryption(SecretKey inboundKey, SecretKey outboundKey, StreamCryptoUtils.IVPair ivs) throws GeneralSecurityException;
}
