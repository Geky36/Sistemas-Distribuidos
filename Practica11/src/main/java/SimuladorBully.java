import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SimuladorBully {
    private final List<String> registroMensajes = new ArrayList<>();
    private final Map<String, Integer> conteoPorTipo = new LinkedHashMap<>();
    private boolean modoSilencioso = false;

    public SimuladorBully() {
        conteoPorTipo.put("PING", 0);
        conteoPorTipo.put("ELECTION", 0);
        conteoPorTipo.put("OK", 0);
        conteoPorTipo.put("COORDINATOR", 0);
    }

    public void setModoSilencioso(boolean modoSilencioso) {
        this.modoSilencioso = modoSilencioso;
    }

    public void registrarMensaje(Proceso origen, Proceso destino, String tipo, boolean entregado) {
        conteoPorTipo.put(tipo, conteoPorTipo.getOrDefault(tipo, 0) + 1);
        String estadoEntrega = entregado ? "Entregado" : "Sin respuesta (Inactivo)";
        String entrada = String.format("P%d -> P%d | %-11s | %s",
                origen.getId(), destino.getId(), tipo, estadoEntrega);
        registroMensajes.add(entrada);

        if (!modoSilencioso) {
            System.out.println("  " + entrada);
        }
    }

    public int getTotalMensajesEleccion() {
        return conteoPorTipo.get("ELECTION")
             + conteoPorTipo.get("OK")
             + conteoPorTipo.get("COORDINATOR");
    }

    public int getTotalGeneral() {
        return registroMensajes.size();
    }
}