package com.proyecto.util;

public final class FormatoRespuestaIa {
    private FormatoRespuestaIa() {}

    public static String textoPlano(String texto) {
        if (texto == null || texto.isBlank()) {
            return "";
        }

        String limpio = texto.replace("\r\n", "\n").replace('\r', '\n');


        limpio = limpio.replace("```", "");
        limpio = limpio.replaceAll("(?m)^\\s*#{1,6}\\s*", "");
        limpio = limpio.replaceAll("(?m)^\\s*>\\s?", "");


        limpio = limpio.replaceAll("\\[([^\\]]+)]\\(([^)]+)\\)", "$1");


        limpio = limpio.replaceAll("(?m)^\\s*[-+*]\\s+", "");


        limpio = limpio.replace("**", "");
        limpio = limpio.replace("__", "");
        limpio = limpio.replace("*", "");
        limpio = limpio.replace("`", "");


        limpio = limpio.replaceAll("[ \\t]+(?=\\n)", "");
        limpio = limpio.replaceAll("\\n{3,}", "\n\n");

        return limpio.trim();
    }
}
