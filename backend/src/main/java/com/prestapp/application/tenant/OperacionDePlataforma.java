package com.prestapp.application.tenant;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca un método que opera sobre <b>todos</b> los prestamistas, sin el filtro por prestamista de JPA.
 * <p>
 * Fuera de un request autenticado, leer o escribir entidades de negocio exige un prestamista en el contexto:
 * sin él, la operación falla (no devuelve los datos de todos). Esta anotación abre el contexto de plataforma
 * alrededor del método, <b>antes</b> de su transacción. Usarla solo donde de verdad hace falta cruzar
 * prestamistas: login y recuperación de contraseña (hasta resolver el prestamista por subdominio), jobs
 * programados e inicialización.
 * </p>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperacionDePlataforma {
}
