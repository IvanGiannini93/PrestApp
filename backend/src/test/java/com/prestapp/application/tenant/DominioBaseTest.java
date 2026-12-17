package com.prestapp.application.tenant;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Interpretación de hosts y URLs por subdominio.
 */
class DominioBaseTest {

    private final DominioBase dominio = new DominioBase(" Prestapp.com.AR ");

    @Test
    void leeSoloSubdominiosDePrimerNivelDelDominioBase() {
        assertThat(dominio.subdominio("garcia.prestapp.com.ar")).isEqualTo("garcia");
        assertThat(dominio.subdominio(" GARCIA.Prestapp.com.ar ")).isEqualTo("garcia");
        assertThat(dominio.subdominio("prestapp.com.ar")).isNull();
        assertThat(dominio.subdominio("a.garcia.prestapp.com.ar")).isNull();
        assertThat(dominio.subdominio("garcia.prestapp.com.ar.evil.com")).isNull();
        assertThat(dominio.subdominio("garciaprestapp.com.ar")).isNull();
        assertThat(dominio.subdominio(null)).isNull();
    }

    @Test
    void reconoceElDominioBaseYArmaUrls() {
        assertThat(dominio.esElDominio("PRESTAPP.com.ar")).isTrue();
        assertThat(dominio.esElDominio("garcia.prestapp.com.ar")).isFalse();
        assertThat(dominio.url("garcia", "/login")).isEqualTo("https://garcia.prestapp.com.ar/login");
    }

    @Test
    void sinDominioBaseNoHaySubdominios() {
        DominioBase vacio = new DominioBase("");

        assertThat(vacio.configurado()).isFalse();
        assertThat(vacio.subdominio("garcia.localhost")).isNull();
        assertThat(vacio.esElDominio("")).isFalse();
        assertThatThrownBy(() -> vacio.url("garcia", "/login")).isInstanceOf(IllegalStateException.class);
    }
}
