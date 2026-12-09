package me.steinborn.krypton.mod.shared.network;

import javax.crypto.SecretKey;
import java.security.GeneralSecurityException;

public interface ClientConnectionEncryptionExtension {
    void setupEncryption(SecretKey inboundKey, byte[] inboundIv, SecretKey outboundKey, byte[] outboundIv) throws GeneralSecurityException;
}
