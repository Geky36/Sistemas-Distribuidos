import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Proceso {
    // Atributos base heredados de la Práctica 10 (Algoritmo Bully)
    private final int id;
    private boolean activo;
    private boolean esCoordinador;
    private boolean enEleccion;

    // Atributos extendidos para la Práctica 11 (Tolerancia a Fallas Bizantinas - BFT)
    private TipoFallaBizantina tipoFalla;
    private Voto votoHonesto;
    private final Map<Integer, Voto> votosDirectosRecibidos;
    private final Map<Integer, Map<Integer, Voto>> ecosRecibidos;

    public Proceso(int id) {
        this.id = id;
        this.activo = true;
        this.esCoordinador = false;
        this.enEleccion = false;
        this.tipoFalla = TipoFallaBizantina.NINGUNA;
        this.votoHonesto = Voto.SI;
        this.votosDirectosRecibidos = new LinkedHashMap<>();
        this.ecosRecibidos = new LinkedHashMap<>();
    }

    public int getId() { return id; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public boolean isCoordinador() { return esCoordinador; }
    public void setCoordinador(boolean esCoordinador) { this.esCoordinador = esCoordinador; }
    public boolean isEnEleccion() { return enEleccion; }

    public TipoFallaBizantina getTipoFalla() { return tipoFalla; }
    public void setTipoFalla(TipoFallaBizantina tipoFalla) { this.tipoFalla = tipoFalla; }
    public boolean esBizantino() { return tipoFalla != TipoFallaBizantina.NINGUNA; }

    public Voto getVotoHonesto() { return votoHonesto; }
    public void setVotoHonesto(Voto votoHonesto) { this.votoHonesto = votoHonesto; }
    public Map<Integer, Voto> getVotosDirectosRecibidos() { return votosDirectosRecibidos; }

    // =========================================================================
    // MÉTODOS DE ELECCIÓN BULLY (PRÁCTICA 10)
    // =========================================================================

    public boolean enviarMensaje(String tipoMensaje, Proceso destino, SimuladorBully simulador) {
        if (!this.activo) {
            return false;
        }
        boolean entregado = destino.isActivo();
        simulador.registrarMensaje(this, destino, tipoMensaje, entregado);
        return entregado;
    }

    public Proceso iniciarEleccion(List<Proceso> procesos, SimuladorBully simulador) {
        this.enEleccion = true;
        System.out.println("\n[ELECCIÓN] Proceso P" + this.id + " inicia procedimiento de elección.");
        List<Proceso> superioresActivos = new ArrayList<>();

        for (Proceso p : procesos) {
            if (p.getId() > this.id) {
                boolean respondio = enviarMensaje("ELECTION", p, simulador);
                if (respondio) {
                    p.enviarMensaje("OK", this, simulador);
                    superioresActivos.add(p);
                }
            }
        }

        if (superioresActivos.isEmpty()) {
            for (Proceso p : procesos) {
                p.setCoordinador(p.getId() == this.id);
                p.enEleccion = false;
                if (p.getId() != this.id && p.isActivo()) {
                    enviarMensaje("COORDINATOR", p, simulador);
                }
            }
            System.out.println(">>> Proceso P" + this.id + " se proclama nuevo COORDINADOR.");
            return this;
        }

        Proceso nuevoCoordinador = null;
        for (Proceso superior : superioresActivos) {
            if (!superior.isEnEleccion() && !superior.isCoordinador()) {
                nuevoCoordinador = superior.iniciarEleccion(procesos, simulador);
            } else if (superior.isCoordinador()) {
                nuevoCoordinador = superior;
            }
        }
        this.enEleccion = false;
        return nuevoCoordinador;
    }

    // =========================================================================
    // MÉTODOS DE CONSENSO BFT (PRÁCTICA 11)
    // =========================================================================

    public void reiniciarEstadoRonda() {
        votosDirectosRecibidos.clear();
        ecosRecibidos.clear();
    }

    /**
     * Fase 2: Cada nodo difunde su voto a todos los pares activos.
     * Si es bizantino con EQUIVOCACION_VOTO, envía SI a IDs pares y NO a IDs impares.
     */
    public void emitirVotoBFT(int ronda, List<Proceso> nodosActivos, SimuladorBFT simulador) {
        if (!this.activo) return;

        // Registro de su propio voto
        Voto votoPropio = (tipoFalla == TipoFallaBizantina.MENSAJE_CORRUPTO) ? Voto.INVALIDO : votoHonesto;
        votosDirectosRecibidos.put(this.id, votoPropio);

        for (Proceso destino : nodosActivos) {
            if (destino.getId() == this.id) continue;

            Voto votoAEnviar;
            switch (tipoFalla) {
                case EQUIVOCACION_VOTO:
                    // Comportamiento de doble cara: SI a nodos pares, NO a nodos impares
                    votoAEnviar = (destino.getId() % 2 == 0) ? Voto.SI : Voto.NO;
                    break;
                case MENSAJE_CORRUPTO:
                    votoAEnviar = Voto.INVALIDO;
                    break;
                default:
                    votoAEnviar = this.votoHonesto;
                    break;
            }

            MensajeConsenso msg = new MensajeConsenso(
                    ronda, this.id, destino.getId(), "VOTO", "VOTO=" + votoAEnviar.name());
            simulador.registrarMensajeBFT(msg);
            destino.recibirVotoDirecto(this.id, votoAEnviar);
        }
    }

    public void recibirVotoDirecto(int emisorId, Voto voto) {
        votosDirectosRecibidos.put(emisorId, voto);
    }

    /**
     * Fase 3: Intercambio de testigos (All-to-All Echo) para detectar equivocación.
     */
    public void difundirEcos(int ronda, List<Proceso> nodosActivos, SimuladorBFT simulador) {
        if (!this.activo) return;

        // Guarda su propia observación como testigo de referencia
        ecosRecibidos.put(this.id, new LinkedHashMap<>(votosDirectosRecibidos));

        String resumenVector = serializarVector(votosDirectosRecibidos);
        for (Proceso destino : nodosActivos) {
            if (destino.getId() == this.id) continue;

            Map<Integer, Voto> vectorReportado = new LinkedHashMap<>(votosDirectosRecibidos);
            if (this.tipoFalla == TipoFallaBizantina.EQUIVOCACION_VOTO) {
                // Un nodo bizantino intenta encubrir su contradicción alterando su eco
                vectorReportado.put(this.id, (destino.getId() % 2 == 0) ? Voto.SI : Voto.NO);
            }

            MensajeConsenso eco = new MensajeConsenso(
                    ronda, this.id, destino.getId(), "ECO_VOTO", resumenVector);
            simulador.registrarMensajeBFT(eco);
            destino.recibirEco(this.id, vectorReportado);
        }
    }

    public void recibirEco(int testigoId, Map<Integer, Voto> vectorVotos) {
        ecosRecibidos.put(testigoId, vectorVotos);
    }

    /**
     * Audita los ecos recibidos para identificar nodos que enviaron votos distintos
     * (SI a unos y NO a otros) o payloads inválidos.
     */
    public Set<Integer> detectarNodosBizantinos(List<Proceso> nodosActivos, List<String> logInconsistencias) {
        Set<Integer> sospechosos = new LinkedHashSet<>();

        for (Proceso sujeto : nodosActivos) {
            int sujetoId = sujeto.getId();
            Set<Voto> votosObservadosParaSujeto = new LinkedHashSet<>();
            List<String> detallePorTestigo = new ArrayList<>();

            for (Map.Entry<Integer, Map<Integer, Voto>> entry : ecosRecibidos.entrySet()) {
                int testigoId = entry.getKey();
                if (testigoId == sujetoId) continue; // No confiar en el auto-reporte del sujeto
                Voto v = entry.getValue().get(sujetoId);
                if (v != null) {
                    votosObservadosParaSujeto.add(v);
                    detallePorTestigo.add("P" + testigoId + " recibió " + v);
                }
            }

            if (votosObservadosParaSujeto.contains(Voto.INVALIDO)) {
                sospechosos.add(sujetoId);
                if (logInconsistencias != null) {
                    logInconsistencias.add("Nodo P" + sujetoId + " emitió voto INVALIDO/corrupto.");
                }
            } else if (votosObservadosParaSujeto.size() > 1) {
                sospechosos.add(sujetoId);
                if (logInconsistencias != null) {
                    logInconsistencias.add("EQUIVOCACIÓN en P" + sujetoId + ": envió votos contradictorios ("
                            + String.join(", ", detallePorTestigo) + ").");
                }
            }
        }
        return sospechosos;
    }

    private String serializarVector(Map<Integer, Voto> vector) {
        StringBuilder sb = new StringBuilder("{");
        int count = 0;
        for (Map.Entry<Integer, Voto> e : vector.entrySet()) {
            if (count++ > 0) sb.append(",");
            sb.append("P").append(e.getKey()).append(":").append(e.getValue());
        }
        sb.append("}");
        return sb.toString();
    }

    @Override
    public String toString() {
        String estado = activo ? "Activo" : "Inactivo";
        String rol = esCoordinador ? " (COORDINADOR)" : "";
        String perfil = esBizantino() ? " [BIZANTINO: " + tipoFalla + "]" : " [HONESTO]";
        return "Proceso P" + id + " [" + estado + "]" + rol + perfil;
    }
}