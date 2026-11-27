package com.udea.clima.util;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Normaliza nombres de ciudades y países para que la búsqueda no dependa
 * de mayúsculas, tildes ni espacios extra ("Medellín" == "medellin").
 */
public final class TextoUtil {

    private TextoUtil() {
    }

    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
