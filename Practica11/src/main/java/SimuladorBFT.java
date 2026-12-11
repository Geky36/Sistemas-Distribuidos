import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SimuladorBFT {
    private final List<MensajeConsenso> bitacoraMensajes = new ArrayList<>();
    private boolean modoDetallado = true;

    public void setModoDetallado(boolean modoDetallado) {
        this.modoDetallado = modoDetallado;
    }

    public void registrarMensajeBFT(MensajeConsenso msg) {
        bitacoraMensajes.add(msg);
        if (modoDetallado) {
            System.out.println("  " + msg);
        }
    }

    /**
     * Parte 1: Recupera el escenario de la Práctica 10 (N=5, falla P5, P2 detecta y elige a P4).
     */
    public List<Proceso> recuperarEscenarioBully(int totalProcesos, int idFallido, int idDetector) {
        SimuladorBully simBully = new SimuladorBully();
        simBully.setModoSilencioso(!modoDetallado);

        List<Proceso> procesos = new ArrayList<>();
        for (int i = 1; i <= totalProcesos; i++) {
            procesos.add(new Proceso(i));
        }

        Proceso liderInicial = procesos.get(totalProcesos - 1);
        liderInicial.setCoordinador(true);

        if (idFallido >= 1 && idFallido <= totalProcesos) {
            Proceso caido = procesos.get(idFallido - 1);
            caido.setActivo(false);
            caido.setCoordinador(false);

            Proceso detector = procesos.get(idDetector - 1);
            boolean vive = detector.enviarMensaje("PING", caido, simBully);
            if (!vive) {
                Proceso nuevoCoord = detector.iniciarEleccion(procesos, simBully);
                if (modoDetallado && nuevoCoord != null) {
                    System.out.println("[PARTE 1] Coordinador activo registrado tras Bully: P"
                            + nuevoCoord.getId() + " (Mensajes Bully: " + simBully.getTotalGeneral() + ")");
                }
            }
        }
        return procesos;
    }

    /**
     * Ejecuta una ronda completa de consenso BFT sobre la propuesta "Aprobar Transacción".
     */
    public RegistroRondaBFT ejecutarRondaConsenso(
            String nombreEscenario,
            int ronda,
            List<Proceso> todosProcesos,
            Set<Integer> idsBizantinos,
            Map<Integer, Voto> votosHonestosCustom) {

        bitacoraMensajes.clear();
        long inicioNs = System.nanoTime();

        List<Proceso> activos = new ArrayList<>();
        Proceso coordinador = null;

        for (Proceso p : todosProcesos) {
            p.reiniciarEstadoRonda();
            if (p.isActivo()) {
                activos.add(p);
                if (p.isCoordinador()) {
                    coordinador = p;
                }
                if (idsBizantinos.contains(p.getId())) {
                    p.setTipoFalla(p.isCoordinador()
                            ? TipoFallaBizantina.COORDINADOR_MALICIOSO
                            : TipoFallaBizantina.EQUIVOCACION_VOTO);
                } else {
                    p.setTipoFalla(TipoFallaBizantina.NINGUNA);
                    p.setVotoHonesto(votosHonestosCustom.getOrDefault(p.getId(), Voto.SI));
                }
            }
        }

        if (coordinador == null) {
            throw new IllegalStateException("No existe coordinador activo para ejecutar el consenso.");
        }

        int nActivos = activos.size();
        int fConfig = idsBizantinos.size();
        int cotaRequerida = 3 * fConfig + 1;
        int quorumBFT = 2 * fConfig + 1;

        if (modoDetallado) {
            System.out.printf("%n--- %s | Ronda %d (N_activos=%d, f=%d, Cota 3f+1=%d, Coordinador=P%d) ---%n",
                    nombreEscenario, ronda, nActivos, fConfig, cotaRequerida, coordinador.getId());
        }

        // FASE 1: Coordinador difunde propuesta "Aprobar Transacción"
        for (Proceso p : activos) {
            if (p.getId() == coordinador.getId()) continue;
            registrarMensajeBFT(new MensajeConsenso(
                    ronda, coordinador.getId(), p.getId(), "PROPUESTA", "Aprobar Transacción"));
        }

        // FASE 2: Emisión de votos All-to-All
        for (Proceso p : activos) {
            p.emitirVotoBFT(ronda, activos, this);
        }

        // FASE 3: Intercambio de ecos/testigos All-to-All
        for (Proceso p : activos) {
            p.difundirEcos(ronda, activos, this);
        }

        // FASE 4: Auditoría de inconsistencias y consolidación en el Coordinador
        List<String> inconsistencias = new ArrayList<>();
        Set<Integer> bizantinosDetectados = coordinador.detectarNodosBizantinos(activos, inconsistencias);

        // Si el propio coordinador es malicioso, intenta invertir o dividir el resultado
        if (coordinador.getTipoFalla() == TipoFallaBizantina.COORDINADOR_MALICIOSO) {
            bizantinosDetectados.add(coordinador.getId());
            inconsistencias.add("COORDINADOR MALICIOSO P" + coordinador.getId()
                    + ": intenta difundir decisiones contradictorias (APROBADA a pares, RECHAZADA a impares).");
        }

        int votosSiValidos = 0;
        int votosNoValidos = 0;
        for (Proceso p : activos) {
            if (bizantinosDetectados.contains(p.getId())) continue;
            Voto v = coordinador.getVotosDirectosRecibidos().get(p.getId());
            if (v == Voto.SI) votosSiValidos++;
            else if (v == Voto.NO) votosNoValidos++;
        }

        String decisionFinal;
        boolean cumpleCota = nActivos >= cotaRequerida;

        if (!cumpleCota && (votosSiValidos < quorumBFT && votosNoValidos < quorumBFT)) {
            decisionFinal = "SIN_CONSENSO (FALLA BFT: N=" + nActivos + " < 3f+1=" + cotaRequerida + ")";
        } else if (votosSiValidos >= quorumBFT) {
            decisionFinal = "APROBADA (Consenso BFT válido: " + votosSiValidos + "/" + nActivos + " votos SI)";
        } else if (votosNoValidos >= quorumBFT) {
            decisionFinal = "RECHAZADA (Consenso BFT válido: " + votosNoValidos + "/" + nActivos + " votos NO)";
        } else {
            decisionFinal = "SIN_CONSENSO (Quórum insuficiente: max=" + Math.max(votosSiValidos, votosNoValidos)
                    + " < 2f+1=" + quorumBFT + ")";
        }

        // Difusión de decisión del coordinador hacia réplicas
        for (Proceso p : activos) {
            if (p.getId() == coordinador.getId()) continue;
            String msgDecision = (coordinador.getTipoFalla() == TipoFallaBizantina.COORDINADOR_MALICIOSO)
                    ? ((p.getId() % 2 == 0) ? "APROBADA" : "RECHAZADA")
                    : decisionFinal;
            registrarMensajeBFT(new MensajeConsenso(
                    ronda, coordinador.getId(), p.getId(), "DECISION", msgDecision));
        }

        Map<Integer, Map<Integer, Voto>> snapshotVotos = new LinkedHashMap<>();
        for (Proceso p : activos) {
            snapshotVotos.put(p.getId(), new LinkedHashMap<>(p.getVotosDirectosRecibidos()));
        }

        long finNs = System.nanoTime();
        double tiempoMs = (finNs - inicioNs) / 1_000_000.0;

        if (modoDetallado) {
            System.out.println("  >> Votos válidos contabilizados : SI=" + votosSiValidos + ", NO=" + votosNoValidos
                    + " (Bizantinos aislados: " + bizantinosDetectados + ")");
            if (inconsistencias.isEmpty()) {
                System.out.println("  >> Inconsistencias observadas   : Ninguna (100% coherencia)");
            } else {
                for (String inc : inconsistencias) {
                    System.out.println("  >> Inconsistencia observada   : " + inc);
                }
            }
            System.out.println("  >> Decisión Final               : " + decisionFinal);
        }

        return new RegistroRondaBFT(
                nombreEscenario, ronda, nActivos, fConfig, coordinador.getId(),
                snapshotVotos, inconsistencias, votosSiValidos, votosNoValidos,
                decisionFinal, bitacoraMensajes.size(), tiempoMs
        );
    }

    public List<RegistroRondaBFT> ejecutarSuiteCompleta() {
        List<RegistroRondaBFT> resultados = new ArrayList<>();

        // PARTE 1: Recuperar escenario Práctica 10 (N=5, cae P5, P2 detecta, P4 gana Bully -> 4 activos)
        System.out.println("==========================================================================");
        System.out.println("PARTE 1: RECUPERACIÓN DE ESCENARIO PRÁCTICA 10 (ALGORITMO BULLY)");
        System.out.println("==========================================================================");
        List<Proceso> redBase = recuperarEscenarioBully(5, 5, 2);

        // PARTE 2 & PARTE 4 (f = 0): Consenso simple nominal con N_activos = 4 (P1, P2, P3, P4)
        System.out.println("\n==========================================================================");
        System.out.println("PARTE 2 Y PARTE 4 (f=0): CONSENSO NOMINAL SIN NODOS BIZANTINOS (N=4)");
        System.out.println("==========================================================================");
        resultados.add(ejecutarRondaConsenso(
                "N=4 | f=0 (Nominal)", 1, redBase, Collections.emptySet(), Collections.emptyMap()));

        // PARTE 4 (f = 1): Tolerancia con 1 nodo bizantino (P1) en N_activos = 4 (4 >= 3(1)+1)
        System.out.println("\n==========================================================================");
        System.out.println("PARTE 4 (f=1): CONSENSO CON 1 NODO BIZANTINO EN LÍMITE N=3f+1 (N=4)");
        System.out.println("==========================================================================");
        resultados.add(ejecutarRondaConsenso(
                "N=4 | f=1 (Tolerante)", 1, redBase, Set.of(1), Collections.emptyMap()));

        // PARTE 3 & PARTE 4 (f = 2): Introducción de 2 nodos bizantinos (P1 y P3) en 3 rondas (N=4 < 7)
        System.out.println("\n==========================================================================");
        System.out.println("PARTE 3 Y PARTE 4 (f=2): 2 NODOS BIZANTINOS EN N=4 (VIOLA N >= 3f+1)");
        System.out.println("==========================================================================");
        setModoDetallado(true);
        for (int r = 1; r <= 3; r++) {
            Map<Integer, Voto> votosRonda = new LinkedHashMap<>();
            // En ronda 3 probamos honestos divididos (P2=SI, P4=NO) para evidenciar vulnerabilidad
            if (r == 3) {
                votosRonda.put(2, Voto.SI);
                votosRonda.put(4, Voto.NO);
            }
            resultados.add(ejecutarRondaConsenso(
                    "N=4 | f=2 (Saturación)", r, redBase, Set.of(1, 3), votosRonda));
        }

        // PARTE 4 (Escalamiento N = 7, f = 2): Cumplimiento exacto de N >= 3(2)+1 = 7
        System.out.println("\n==========================================================================");
        System.out.println("PARTE 4 (ESCALAMIENTO N=7, f=2): RESTAURACIÓN DE CONSENSO BFT (7 >= 3f+1)");
        System.out.println("==========================================================================");
        setModoDetallado(false);
        List<Proceso> red7 = recuperarEscenarioBully(8, 8, 2); // N=8 cae P8 -> N_activos=7 (P1..P7), líder P7
        setModoDetallado(true);
        resultados.add(ejecutarRondaConsenso(
                "N=7 | f=2 (Tolerante)", 1, red7, Set.of(1, 3), Collections.emptyMap()));

        return resultados;
    }
}