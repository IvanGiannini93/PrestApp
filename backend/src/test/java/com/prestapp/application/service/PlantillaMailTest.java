package com.prestapp.application.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Versión con formato de los mails: escapa lo que escribe el prestamista o el sistema y pinta el botón con su color.
 */
class PlantillaMailTest {

    @Test
    void escapaElTextoYElEnlaceYUsaElColorDelPrestamista() {
        String html = PlantillaMail.html("García & Hijos <b>", "#1D4ED8", "Hola <script>\n\nSegundo párrafo",
                new BotonMail("Entrar \"ya\"", "https://x.test/a?b=1&c=2"), "Firma\nCon dos líneas");

        assertThat(html)
                .contains("García &amp; Hijos &lt;b&gt;")
                .contains("<p style=\"margin:0 0 16px;\">Hola &lt;script&gt;</p>")
                .contains("<p style=\"margin:0 0 16px;\">Segundo párrafo</p>")
                .contains("href=\"https://x.test/a?b=1&amp;c=2\"")
                .contains("Entrar &quot;ya&quot;")
                .contains("background:#1D4ED8")
                .contains("Firma<br>Con dos líneas")
                .doesNotContain("<script>", "<b>");
    }

    @Test
    void sinBotonNoHayEnlace() {
        String html = PlantillaMail.html("Demo", "#217A4B", "Texto", null, "Firma");

        assertThat(html).doesNotContain("<a ").doesNotContain("Si el botón no funciona");
    }
}
