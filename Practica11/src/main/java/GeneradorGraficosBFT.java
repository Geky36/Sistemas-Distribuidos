import java.awt.Color;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.util.List;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.data.category.DefaultCategoryDataset;

public class GeneradorGraficosBFT {

    public static void exportarGraficos(List<RegistroRondaBFT> resultados, String directorioSalida) {
        File dir = new File(directorioSalida);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        generarGraficoVotosEInconsistencias(resultados, new File(dir, "grafico_consenso_bft.png"));
        generarGraficoComplejidadMensajes(new File(dir, "grafico_complejidad_mensajes.png"));
    }

    private static void generarGraficoVotosEInconsistencias(List<RegistroRondaBFT> resultados, File archivo) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (RegistroRondaBFT r : resultados) {
            if (r.ronda > 1) continue; // Tomar la ronda representativa de cada configuración
            String etiqueta = r.nombreEscenario;
            dataset.addValue(r.votosValidosSi, "Votos Válidos (SI)", etiqueta);
            dataset.addValue(r.nodosBizantinosConfigurados, "Nodos Bizantinos (f)", etiqueta);
            dataset.addValue(2 * r.nodosBizantinosConfigurados + 1, "Quórum BFT Requerido (2f+1)", etiqueta);
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "Evaluación de Consenso BFT: Votos Válidos vs. Quórum Requerido (2f+1)",
                "Configuración Experimental (N nodos activos, f bizantinos)",
                "Cantidad de Nodos / Votos",
                dataset,
                PlotOrientation.VERTICAL,
                true, true, false
        );

        chart.setBackgroundPaint(Color.WHITE);
        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(245, 247, 250));
        plot.setRangeGridlinePaint(Color.LIGHT_GRAY);

        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, new Color(46, 125, 50));   // Verde: Votos válidos
        renderer.setSeriesPaint(1, new Color(198, 40, 40));   // Rojo: Nodos bizantinos
        renderer.setSeriesPaint(2, new Color(21, 101, 192));  // Azul: Quórum requerido

        try {
            ChartUtils.saveChartAsPNG(archivo, chart, 960, 540);
            System.out.println("[JFreeChart] Gráfico exportado: " + archivo.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("[ERROR JFreeChart] No se pudo guardar " + archivo.getName() + ": " + e.getMessage());
        }
    }

    private static void generarGraficoComplejidadMensajes(File archivo) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        int[] tamanos = {4, 5, 7, 10, 15, 20};

        for (int n : tamanos) {
            // Peor caso Bully: sum_{k=1}^{N-1} (N - k) + sum_{k=2}^{N-1} (N - k) + (N - 1)
            int mensajesBullyPeorCaso = (n * (n - 1)) + (n - 1);
            // Protocolo BFT 4 fases: 2N^2 - 2
            int mensajesBFT = 2 * n * n - 2;

            String cat = "N = " + n;
            dataset.addValue(mensajesBullyPeorCaso, "Bully (Crash-Fault O(N²))", cat);
            dataset.addValue(mensajesBFT, "Consenso BFT (Byzantine O(N²))", cat);
        }

        JFreeChart chart = ChartFactory.createLineChart(
                "Sobrecarga de Comunicación: Elección Bully vs. Consenso BFT",
                "Tamaño de Red Activa (N)",
                "Mensajes Intercambiados por Ronda",
                dataset,
                PlotOrientation.VERTICAL,
                true, true, false
        );

        chart.getTitle().setFont(new Font("SansSerif", Font.BOLD, 15));
        chart.setBackgroundPaint(Color.WHITE);
        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(245, 247, 250));

        try {
            ChartUtils.saveChartAsPNG(archivo, chart, 960, 540);
            System.out.println("[JFreeChart] Gráfico exportado: " + archivo.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("[ERROR JFreeChart] No se pudo guardar " + archivo.getName() + ": " + e.getMessage());
        }
    }
}