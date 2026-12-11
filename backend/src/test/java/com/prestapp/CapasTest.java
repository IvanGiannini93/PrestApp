package com.prestapp;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dependencias entre capas: {@code domain} no usa ninguna otra; {@code application} no usa {@code web} ni {@code infrastructure}.
 * Revisa el código fuente (imports y nombres completos).
 */
class CapasTest {

    private static final Path FUENTES = Path.of("src/main/java/com/prestapp");

    @Test
    void domainNoDependeDeOtrasCapas() throws IOException {
        assertThat(archivosQueUsan("domain", Pattern.compile("com\\.prestapp\\.(application|infrastructure|web)\\b")))
                .isEmpty();
    }

    @Test
    void applicationNoDependeDeWebNiDeInfrastructure() throws IOException {
        // Lo que application necesita de afuera (mail, tokens) lo pide con interfaces de application/port.
        assertThat(archivosQueUsan("application", Pattern.compile("com\\.prestapp\\.(web|infrastructure)\\b")))
                .isEmpty();
    }

    private static List<String> archivosQueUsan(String capa, Pattern dependencia) throws IOException {
        Path raiz = FUENTES.resolve(capa);
        assertThat(raiz).isDirectory();
        try (Stream<Path> archivos = Files.walk(raiz)) {
            return archivos
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> dependencia.matcher(leer(p)).find())
                    .map(p -> FUENTES.relativize(p).toString())
                    .toList();
        }
    }

    private static String leer(Path archivo) {
        try {
            return Files.readString(archivo);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + archivo, e);
        }
    }
}
