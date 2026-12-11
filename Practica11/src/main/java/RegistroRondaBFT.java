import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RegistroRondaBFT {
    public final String nombreEscenario;
    public final int ronda;
    public final int nodosActivos;
    public final int nodosBizantinosConfigurados;
    public final int cotaMinimaRequerida; // 3f + 1
    public final boolean cumpleCotaBFT;
    public final int idCoordinador;
    public final Map<Integer, Map<Integer, Voto>> matrizVotosRecibidos;
    public final List<String> inconsistenciasObservadas;
    public final int votosValidosSi;
    public final int votosValidosNo;
    public final String decisionFinal;
    public final int mensajesIntercambiados;
    public final double tiempoEjecucionMs;

    public RegistroRondaBFT(String nombreEscenario, int ronda, int nodosActivos,
                            int nodosBizantinosConfigurados, int idCoordinador,
                            Map<Integer, Map<Integer, Voto>> matrizVotosRecibidos,
                            List<String> inconsistenciasObservadas,
                            int votosValidosSi, int votosValidosNo,
                            String decisionFinal, int mensajesIntercambiados,
                            double tiempoEjecucionMs) {
        this.nombreEscenario = nombreEscenario;
        this.ronda = ronda;
        this.nodosActivos = nodosActivos;
        this.nodosBizantinosConfigurados = nodosBizantinosConfigurados;
        this.cotaMinimaRequerida = 3 * nodosBizantinosConfigurados + 1;
        this.cumpleCotaBFT = nodosActivos >= this.cotaMinimaRequerida;
        this.idCoordinador = idCoordinador;
        this.matrizVotosRecibidos = matrizVotosRecibidos;
        this.inconsistenciasObservadas = new ArrayList<>(inconsistenciasObservadas);
        this.votosValidosSi = votosValidosSi;
        this.votosValidosNo = votosValidosNo;
        this.decisionFinal = decisionFinal;
        this.mensajesIntercambiados = mensajesIntercambiados;
        this.tiempoEjecucionMs = tiempoEjecucionMs;
    }
}