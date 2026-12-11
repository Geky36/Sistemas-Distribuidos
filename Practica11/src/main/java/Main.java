import java.util.List;

public class Main {
    public static void main(String[] args) {
        System.out.println("**************************************************************************");
        System.out.println("* UNIVERSIDAD NACIONAL DE LOJA - SISTEMAS DISTRIBUIDOS (PRÁCTICA NRO. 11) *");
        System.out.println("* SIMULADOR DE TOLERANCIA A FALLAS BIZANTINAS (BFT) SOBRE BASE BULLY     *");
        System.out.println("**************************************************************************");

        SimuladorBFT simulador = new SimuladorBFT();
        List<RegistroRondaBFT> resultados = simulador.ejecutarSuiteCompleta();

        System.out.println("\n==========================================================================");
        System.out.println("TABLA RESUMEN COMPARATIVA (PARTE 4: EVALUACIÓN DE COTA N >= 3f + 1)");
        System.out.println("==========================================================================");
        System.out.printf("%-24s | %-5s | %-4s | %-3s | %-6s | %-7s | %-9s | %-40s%n",
                "Escenario", "Ronda", "N_act", "f", "3f+1", "Cumple", "Mensajes", "Decisión Final");
        System.out.println("--------------------------------------------------------------------------------------------------------------------");

        for (RegistroRondaBFT r : resultados) {
            System.out.printf("%-24s | %-5d | %-4d | %-3d | %-6d | %-7s | %-9d | %-40s%n",
                    r.nombreEscenario,
                    r.ronda,
                    r.nodosActivos,
                    r.nodosBizantinosConfigurados,
                    r.cotaMinimaRequerida,
                    r.cumpleCotaBFT ? "SÍ" : "NO",
                    r.mensajesIntercambiados,
                    r.decisionFinal);
        }

        // Exportación de gráficos estadísticos con JFreeChart si la librería está disponible en el classpath
        try {
            Class.forName("org.jfree.chart.ChartFactory");
            GeneradorGraficosBFT.exportarGraficos(resultados, "resultados");
        } catch (ClassNotFoundException e) {
            System.out.println("\n[AVISO] JFreeChart no detectado en classpath directo; ejecute con 'mvn test-compile exec:java' para generar PNGs.");
        }
    }
}