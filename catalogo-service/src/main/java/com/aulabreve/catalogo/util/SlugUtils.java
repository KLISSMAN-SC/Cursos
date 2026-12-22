package com.aulabreve.catalogo.util;

import java.text.Normalizer;
import java.util.Locale;

public final class SlugUtils {

    private SlugUtils() {
    }

    public static String generar(String texto) {

        String normalizado = Normalizer.normalize(
            texto,
            Normalizer.Form.NFD
        );

        return normalizado
            .replaceAll("\\p{M}", "")
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("^-+|-+$", "");
    }
}
