package com.visualizer.oopgraphvisualizer;

import com.visualizer.oopgraphvisualizer.export.HtmlGenerator;
import com.visualizer.oopgraphvisualizer.parser.ProjectAnalyzer;

import javax.swing.*;
import java.awt.*;
import java.io.File;

public class OopGraphVisualizer {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}

            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Analiz Edilecek Java Projesinin Klasörünü Seçin");
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

            int result = chooser.showOpenDialog(null);
            if (result != JFileChooser.APPROVE_OPTION) {
                System.out.println("Klasör seçimi iptal edildi.");
                return;
            }

            File selectedDir = chooser.getSelectedFile();
            System.out.println("Analiz ediliyor: " + selectedDir.getAbsolutePath());

            try {
                ProjectAnalyzer analyzer = new ProjectAnalyzer();
                analyzer.analyzeDirectory(selectedDir);

                // Klasör adı "src" ise bir üst proje klasörünün adını al
                String projectName = resolveProjectName(selectedDir);
                String safeFileName = projectName.replaceAll("[^a-zA-Z0-9-_]", "_") + "-harita.html";

                HtmlGenerator generator = new HtmlGenerator();
                File outputHtml = new File(safeFileName);
                generator.generateHtml(analyzer.getNodes(), analyzer.getEdges(), outputHtml);

                System.out.println("Harita kaydedildi: " + outputHtml.getAbsolutePath());

                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().browse(outputHtml.toURI());
                } else {
                    JOptionPane.showMessageDialog(null, "Grafik oluşturuldu: " + outputHtml.getAbsolutePath());
                }
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Hata oluştu: " + e.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static String resolveProjectName(File dir) {
        String name = dir.getName();
        if (name.equalsIgnoreCase("src") && dir.getParentFile() != null) {
            return dir.getParentFile().getName();
        }
        return name;
    }
}
