package com.prestapp.application.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * El pedido de préstamo cumple las reglas configuradas ({@code app.prestamos.*}) y la fecha de primer cobro
 * no es anterior a hoy (según el {@code Clock} de la aplicación). Cada regla incumplida es un error del campo.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ReglasPrestamoValidator.class)
public @interface ReglasPrestamoValidas {

    String message() default "El préstamo no cumple las reglas configuradas";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
