package com.prestapp.application.service;

/**
 * La acción principal de un mail: un botón en la versión con formato y una línea «texto: enlace» en la de texto.
 *
 * @param texto lo que dice el botón (ej. «Elegir mi contraseña»)
 * @param url   adónde lleva
 */
public record BotonMail(String texto, String url) {
}
