package com.prestapp;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Para un {@link IntegrationTest} que necesita correr sin el contexto de plataforma que
 * {@link ContextoPlataformaEnTests} abre por defecto: así se prueba lo que pasa en producción, donde fuera de un
 * request autenticado nadie abre un contexto por vos.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface SinContextoPorDefecto {
}
