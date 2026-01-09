package com.example.udp;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

public class EncryptionServiceTest {

    @Test
    public void testEncryptionDecryption() {
        EncryptionService service = new EncryptionService();
        String originalText = "Hello World";
        byte[] input = originalText.getBytes(StandardCharsets.UTF_8);

        byte[] encrypted = service.encrypt(input);
        Assertions.assertNotEquals(new String(encrypted, StandardCharsets.UTF_8), originalText);

        byte[] decrypted = service.decrypt(encrypted);
        String decryptedText = new String(decrypted, StandardCharsets.UTF_8);

        Assertions.assertEquals(originalText, decryptedText);
    }
}
