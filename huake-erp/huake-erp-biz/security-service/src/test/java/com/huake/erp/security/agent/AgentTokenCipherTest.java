package com.huake.erp.security.agent;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentTokenCipherTest {

    private static final String TOKEN = "jf_abcdefghijklmnopqrstuvwxyz0123456789ABCDEFG";

    private static String key(int fill) {
        byte[] bytes = new byte[32];
        java.util.Arrays.fill(bytes, (byte) fill);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Test
    void encryptThenDecryptRoundTrip() {
        AgentTokenCipher cipher = new AgentTokenCipher(key(1));
        String first = cipher.encrypt(TOKEN);
        String second = cipher.encrypt(TOKEN);

        assertTrue(first.startsWith("v1:"));
        assertTrue(first.length() <= 128, "密文需能放入 token_cipher varchar(128)");
        assertNotEquals(first, second, "每次加密使用随机 IV");
        assertEquals(TOKEN, cipher.decrypt(first));
        assertEquals(TOKEN, cipher.decrypt(second));
    }

    @Test
    void missingOrInvalidKeyDisablesViewing() {
        assertNull(new AgentTokenCipher("").encrypt(TOKEN));
        assertNull(new AgentTokenCipher("not-base64!").encrypt(TOKEN));
        assertNull(new AgentTokenCipher(Base64.getEncoder().encodeToString(new byte[10])).encrypt(TOKEN));
        assertNull(new AgentTokenCipher("").decrypt("v1:AAAA"));
    }

    @Test
    void decryptFailsSafelyWithOtherKeyOrBadInput() {
        String cipherText = new AgentTokenCipher(key(1)).encrypt(TOKEN);
        AgentTokenCipher other = new AgentTokenCipher(key(2));

        assertNull(other.decrypt(cipherText));
        assertNull(other.decrypt(null));
        assertNull(other.decrypt("plain"));
        assertNull(other.decrypt("v1:AAAA"));
    }
}
