package android.util;

/** Does what Android does with the DEFAULT flags. The one in Android's library for tests does nothing. */
public class Base64 {
    public static final int DEFAULT = 0;

    public static String encodeToString(byte[] input, int flags) {
        return java.util.Base64.getMimeEncoder(76, new byte[]{'\n'}).encodeToString(input) + "\n";
    }

    public static byte[] decode(byte[] input, int flags) {
        return java.util.Base64.getMimeDecoder().decode(input);
    }
}
