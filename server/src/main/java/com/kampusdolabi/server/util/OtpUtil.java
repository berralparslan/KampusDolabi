package com.kampusdolabi.server.util;

import java.security.SecureRandom;
import java.util.Locale;

public final class OtpUtil {

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private OtpUtil() {
    }

    public static String kodUret() {
        return String.format(
                Locale.ROOT, "%06d",
                RANDOM.nextInt(1000000));
    }
}