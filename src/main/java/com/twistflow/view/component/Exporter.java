package com.twistflow.view.component;

import java.awt.Component;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;

/**
 * Cetak dan ekspor tanpa pustaka tambahan.
 * Cetak PDF: dokumen dibuat sebagai HTML lalu dibuka di browser dan dialog cetak muncul
 * (pilih "Simpan sebagai PDF"). Ekspor Excel: file CSV yang bisa dibuka di Excel.
 */
public final class Exporter {

    private static final String STYLE = "body{font-family:Segoe UI,Arial,sans-serif;color:#2A211A;margin:32px;}"
            + "h1{font-size:22px;margin:0 0 4px}h2{font-size:15px;margin:22px 0 8px}"
            + "table{border-collapse:collapse;width:100%;margin:6px 0}th,td{border-bottom:1px solid #E6DDCF;"
            + "padding:7px 8px;text-align:left;font-size:13px}th{font-size:11px;color:#5E5143}"
            + ".r{text-align:right}.muted{color:#5E5143;font-size:12px}.total td{font-weight:bold;border-top:2px solid #2A211A}"
            + ".box{border:1px solid #E6DDCF;border-radius:8px;padding:16px;max-width:560px}"
            + "@media print{body{margin:12mm}}";

    private Exporter() {
    }

    public static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Membuka dokumen HTML di browser dan memicu dialog cetak. */
    public static void printHtml(Component parent, String title, String bodyHtml) {
        try {
            File f = File.createTempFile("twistflow-", ".html");
            f.deleteOnExit();
            String html = "<!doctype html><html><head><meta charset=\"utf-8\"><title>" + esc(title) + "</title><style>"
                    + STYLE + "</style></head><body>" + bodyHtml
                    + "<script>window.onload=function(){window.print();}</script></body></html>";
            Files.writeString(f.toPath(), html, StandardCharsets.UTF_8);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(f.toURI());
            } else {
                JOptionPane.showMessageDialog(parent, "Dokumen tersimpan di:\n" + f.getAbsolutePath());
            }
        } catch (IOException | RuntimeException e) {
            JOptionPane.showMessageDialog(parent, "Gagal membuat dokumen: " + e.getMessage(), "Cetak",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Menyimpan baris-baris tabel sebagai CSV (pemisah titik koma, cocok untuk Excel Indonesia). */
    public static boolean saveCsv(Component parent, String suggestedName, List<String[]> rows) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(suggestedName));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return false;
        }
        File f = fc.getSelectedFile();
        try (Writer w = new OutputStreamWriter(Files.newOutputStream(f.toPath()), StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            for (String[] r : rows) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < r.length; i++) {
                    if (i > 0) {
                        sb.append(';');
                    }
                    sb.append('"').append(r[i].replace("\"", "\"\"")).append('"');
                }
                w.write(sb.append("\r\n").toString());
            }
            JOptionPane.showMessageDialog(parent, "Tersimpan: " + f.getAbsolutePath());
            return true;
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, "Gagal menyimpan: " + e.getMessage(), "Ekspor",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }
}
