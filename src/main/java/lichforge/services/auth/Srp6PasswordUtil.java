package lichforge.services.auth;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Locale;

/**
 * Gera salt/verifier SRP6 no mesmo formato usado pelo AzerothCore no comando
 * {@code account create}. Assim a conta criada direto no banco loga normalmente.
 */
public final class Srp6PasswordUtil {

    private static final BigInteger N = new BigInteger(
            "894B645E89E1535BBDAD5B8B290650530801B18EBFBF5E8FAB3C82872A3E9BB7", 16);
    private static final BigInteger G = BigInteger.valueOf(7);
    private static final SecureRandom RANDOM = new SecureRandom();

    private Srp6PasswordUtil() {
    }

    public record Srp6Data(byte[] salt, byte[] verifier) {
    }

    public static Srp6Data generate(String username, String password) {
        byte[] salt = new byte[32];
        RANDOM.nextBytes(salt);
        return new Srp6Data(salt, calculateVerifier(username, password, salt));
    }

    /** Compara a senha digitada com o verifier SRP6 gravado em auth.account. */
    public static boolean matches(String username, String password, byte[] salt, byte[] verifier) {
        if (salt == null || verifier == null || password == null) {
            return false;
        }
        return MessageDigest.isEqual(verifier, calculateVerifier(username, password, salt));
    }

    /**
     * v = g ^ H(s || H(U || ':' || P)) mod N, com U e P em maiúsculas.
     * O BigNumber do core lê os bytes como little-endian, por isso o reverse.
     */
    public static byte[] calculateVerifier(String username, String password, byte[] salt) {
        if (username == null || password == null) {
            throw new IllegalArgumentException("Usuário e senha são obrigatórios.");
        }

        try {
            byte[] user = username.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
            byte[] pass = password.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);

            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            sha1.update(user);
            sha1.update((byte) ':');
            sha1.update(pass);
            byte[] h1 = sha1.digest();

            sha1.reset();
            sha1.update(salt);
            sha1.update(h1);
            byte[] h2 = sha1.digest();

            BigInteger x = new BigInteger(1, reverse(h2));
            BigInteger v = G.modPow(x, N);

            // ToByteArray<32>() do core também grava em little-endian.
            return reverse(toFixedLength(v, 32));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 não disponível", e);
        }
    }

    private static byte[] reverse(byte[] value) {
        byte[] out = value.clone();
        for (int i = 0, j = out.length - 1; i < j; i++, j--) {
            byte tmp = out[i];
            out[i] = out[j];
            out[j] = tmp;
        }
        return out;
    }

    private static byte[] toFixedLength(BigInteger value, int length) {
        byte[] bytes = value.toByteArray();
        if (bytes.length > length) {
            byte[] trimmed = new byte[length];
            System.arraycopy(bytes, bytes.length - length, trimmed, 0, length);
            return trimmed;
        }
        if (bytes.length == length) {
            return bytes;
        }
        byte[] out = new byte[length];
        System.arraycopy(bytes, 0, out, length - bytes.length, bytes.length);
        return out;
    }
}
