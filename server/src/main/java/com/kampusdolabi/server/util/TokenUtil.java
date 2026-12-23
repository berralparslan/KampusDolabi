package com.kampusdolabi.server.util;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;

public final class TokenUtil {

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private TokenUtil() {}

    public static String tokenUret() {

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    public static String hashle(String token) {

        try {
            MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
                )
            );

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}