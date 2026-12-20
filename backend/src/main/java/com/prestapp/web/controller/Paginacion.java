package com.prestapp.web.controller;

import org.springframework.data.domain.PageRequest;

/**
 * Página pedida por query params, acotada: página ≥ 0 y tamaño entre 1 y el máximo del endpoint.
 * Evita que un {@code size} enorme traiga toda la tabla en un solo request.
 */
final class Paginacion {

    /** Préstamos: coincide con {@code default_batch_fetch_size}, así las cuotas de la página salen en una consulta. */
    static final int MAXIMO_PRESTAMOS = 100;

    /** Clientes: el selector del formulario de préstamo los pide todos (hasta 1000) y no tienen relaciones que cargar. */
    static final int MAXIMO_CLIENTES = 1000;

    /** Préstamos atrasados del inicio: se muestran de a 20 y se piden más con «Ver más». */
    static final int MAXIMO_ATRASADAS = 50;

    private Paginacion() {
    }

    static PageRequest de(int pagina, int tamanio, int maximo) {
        return PageRequest.of(Math.max(0, pagina), Math.clamp(tamanio, 1, maximo));
    }
}
