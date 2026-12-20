package com.prestapp.application.service;

/**
 * Versión con formato de los mails: el nombre del prestamista arriba, los párrafos, un solo botón con su color y la
 * firma. HTML simple con estilos en línea y tablas, que es lo que respetan los clientes de correo.
 */
final class PlantillaMail {

    private PlantillaMail() {
    }

    /**
     * @param nombre nombre visible del prestamista
     * @param color  color del botón y del encabezado, en hexadecimal
     * @param texto  cuerpo en texto plano: los párrafos se separan con una línea en blanco
     * @param boton  acción principal (opcional)
     * @param firma  firma del prestamista
     * @return el mail en HTML
     */
    static String html(String nombre, String color, String texto, BotonMail boton, String firma) {
        StringBuilder html = new StringBuilder()
                .append("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"UTF-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"></head>")
                .append("<body style=\"margin:0;padding:0;background:#F3F4F6;\">")
                .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" ")
                .append("style=\"background:#F3F4F6;padding:24px 12px;\"><tr><td align=\"center\">")
                .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:560px;")
                .append("background:#FFFFFF;border-radius:12px;font-family:Arial,Helvetica,sans-serif;color:#111827;\">")
                .append("<tr><td style=\"padding:20px 28px;border-bottom:4px solid ").append(color).append(";")
                .append("font-size:18px;font-weight:bold;color:").append(color).append(";\">").append(escapar(nombre))
                .append("</td></tr><tr><td style=\"padding:24px 28px;font-size:16px;line-height:1.5;\">");
        for (String parrafo : texto.split("\n\n")) {
            html.append("<p style=\"margin:0 0 16px;\">").append(escapar(parrafo).replace("\n", "<br>")).append("</p>");
        }
        if (boton != null) {
            html.append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" style=\"margin:8px 0 16px;\"><tr>")
                    .append("<td style=\"border-radius:8px;background:").append(color).append(";\">")
                    .append("<a href=\"").append(escapar(boton.url())).append("\" style=\"display:inline-block;")
                    .append("padding:14px 24px;font-size:16px;font-weight:bold;color:#FFFFFF;text-decoration:none;")
                    .append("border-radius:8px;\">").append(escapar(boton.texto())).append("</a></td></tr></table>")
                    .append("<p style=\"margin:0 0 16px;font-size:13px;color:#4B5563;\">Si el botón no funciona, ")
                    .append("copiá este enlace en el navegador:<br><span style=\"word-break:break-all;\">")
                    .append(escapar(boton.url())).append("</span></p>");
        }
        return html.append("<p style=\"margin:24px 0 0;color:#4B5563;\">Saludos,<br>")
                .append(escapar(firma).replace("\n", "<br>"))
                .append("</p></td></tr></table></td></tr></table></body></html>")
                .toString();
    }

    private static String escapar(String texto) {
        return texto == null ? "" : texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
