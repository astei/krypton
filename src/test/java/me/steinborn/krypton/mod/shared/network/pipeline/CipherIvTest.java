package me.steinborn.krypton.mod.shared.network.pipeline;

import com.velocitypowered.natives.encryption.VelocityCipher;
import com.velocitypowered.natives.util.Natives;
import com.velocitypowered.natives.util.MoreByteBufUtils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

// 26.4+ uses a per-direction IV instead of key-as-IV; our cipher must match vanilla's AES/CFB8 byte-for-byte.
class CipherIvTest {
    @Test
    void matchesVanillaCfb8WithSeparateIv() throws Exception {
        Random random = new Random(1);
        byte[] keyBytes = new byte[16], iv = new byte[16], data = new byte[1024];
        random.nextBytes(keyBytes);
        random.nextBytes(iv);
        random.nextBytes(data);
        SecretKeySpec key = new SecretKeySpec(keyBytes, "AES");

        Cipher vanilla = Cipher.getInstance("AES/CFB8/NoPadding");
        vanilla.init(Cipher.ENCRYPT_MODE, key, new IvParameterSpec(iv));
        byte[] expected = vanilla.doFinal(data);

        VelocityCipher ours = Natives.cipher.get().forEncryption(key, iv);
        ByteBuf buf = MoreByteBufUtils.ensureCompatible(ByteBufAllocator.DEFAULT, ours, Unpooled.wrappedBuffer(data));
        ours.process(buf);
        assertArrayEquals(expected, ByteBufUtil.getBytes(buf));
        buf.release();
        ours.close();
    }
}
