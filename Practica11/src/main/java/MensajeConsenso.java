import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class MensajeConsenso {
    private final int ronda;
    private final int emisorId;
    private final int receptorId;
    private final String tipo; // PROPUESTA, VOTO, ECO_VOTO, DECISION
    private final String contenido;
    private final String digestSha256;

    public MensajeConsenso(int ronda, int emisorId, int receptorId, String tipo, String contenido) {
        this.ronda = ronda;
        this.emisorId = emisorId;
        this.receptorId = receptorId;
        this.tipo = tipo;
        this.contenido = contenido;
        this.digestSha256 = calcularHash(ronda + "|" + emisorId + "|" + receptorId + "|" + tipo + "|" + contenido);
    }

    private static String calcularHash(String entrada) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(entrada.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 6; i++) { // Resumen de 12 caracteres hex para trazabilidad en logs
                hex.append(String.format("%02x", hash[i]));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            return "000000000000";
        }
    }

    public int getRonda() { return ronda; }
    public int getEmisorId() { return emisorId; }
    public int getReceptorId() { return receptorId; }
    public String getTipo() { return tipo; }
    public String getContenido() { return contenido; }
    public String getDigestSha256() { return digestSha256; }

    @Override
    public String toString() {
        return String.format("[R%d] P%d -> P%d | %-9s | %-22s | hash:%s",
                ronda, emisorId, receptorId, tipo, contenido, digestSha256);
    }
}