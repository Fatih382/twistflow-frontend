package com.twistflow.util;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Format angka dan tanggal gaya Indonesia (1.234,5). */
public final class Fmt {

    private static final Locale ID = Locale.forLanguageTag("id-ID");

    private Fmt() {
    }

    /** Angka dengan paling banyak maxDecimals desimal (tanpa nol di belakang). */
    public static String num(double v, int maxDecimals) {
        NumberFormat nf = NumberFormat.getNumberInstance(ID);
        nf.setMaximumFractionDigits(maxDecimals);
        nf.setMinimumFractionDigits(0);
        return nf.format(v);
    }

    /** Angka dengan jumlah desimal tetap. */
    public static String fixed(double v, int decimals) {
        NumberFormat nf = NumberFormat.getNumberInstance(ID);
        nf.setMaximumFractionDigits(decimals);
        nf.setMinimumFractionDigits(decimals);
        return nf.format(v);
    }

    public static String pcs(int v) {
        return num(v, 0) + " pcs";
    }

    public static String meter(double v) {
        return num(v, 1) + " m";
    }

    public static String percent(double v, int decimals) {
        return fixed(v, decimals) + "%";
    }

    public static String rupiah(long v) {
        return "Rp " + num(v, 0);
    }

    public static String date(LocalDate d) {
        return d.format(DateTimeFormatter.ofPattern("d MMM yyyy", ID));
    }

    public static String shortDate(LocalDate d) {
        return d.format(DateTimeFormatter.ofPattern("d MMM", ID));
    }

    /** Inisial dari nama: "Ibu Sari" menjadi "IS". */
    public static String initials(String name) {
        String[] p = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < p.length && sb.length() < 2; i++) {
            if (!p[i].isEmpty()) {
                sb.append(Character.toUpperCase(p[i].charAt(0)));
            }
        }
        return sb.toString();
    }
}
