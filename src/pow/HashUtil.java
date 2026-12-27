package pow;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Small helper around the SHA-256 implementation that ships with Java. */
public final class HashUtil {

    private HashUtil() { }

    public static MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            // Every Java platform must provide SHA-256, so this should never happen.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    /** Hashes UTF-8 text and returns 64 lower-case hexadecimal characters. */
    public static String sha256(String text) {
        return toHex(newSha256().digest(text.getBytes(StandardCharsets.UTF_8)));
    }

    public static String toHex(byte[] bytes) {
        return HexFormat.of().formatHex(bytes);
    }

    /** True if the hash starts with at least 'zeroes' hexadecimal zeroes. */
    public static boolean hasLeadingZeroes(byte[] hash, int zeroes) {
        for (int i = 0; i < zeroes; i++) {
            // One byte holds two hexadecimal digits: high half first, then low half.
            int digit = (i % 2 == 0) ? (hash[i / 2] >> 4) & 0x0F : hash[i / 2] & 0x0F;
            if (digit != 0) {
                return false;
            }
        }
        return true;
    }
}
