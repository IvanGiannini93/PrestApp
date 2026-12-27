package com.prestapp.application.validation;

import com.prestapp.application.config.ReglasPrestamo;
import com.prestapp.application.config.ReglasVigentes;
import com.prestapp.application.dto.request.PrestamoRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Valida un {@link PrestamoRequest} contra las {@link ReglasPrestamo} del prestamista actual ({@link ReglasVigentes}) y el
 * {@link Clock} (su "hoy"). Spring lo instancia (inyecta las reglas y el reloj).
 * Los campos nulos los rechaza {@code @NotNull} del DTO; acá se saltean.
 */
public class ReglasPrestamoValidator implements ConstraintValidator<ReglasPrestamoValidas, PrestamoRequest> {

    private final ReglasVigentes reglasVigentes;
    private final Clock clock;

    /**
     * @param reglasVigentes reglas del prestamista actual
     * @param clock  reloj de la aplicación (zona configurada)
     */
    public ReglasPrestamoValidator(ReglasVigentes reglasVigentes, Clock clock) {
        this.reglasVigentes = reglasVigentes;
        this.clock = clock;
    }

    @Override
    public boolean isValid(PrestamoRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        ReglasPrestamo reglas = reglasVigentes.actuales();
        boolean valido = true;

        BigDecimal monto = request.getMonto();
        if (monto != null && monto.compareTo(reglas.montoMinimo()) < 0) {
            valido = error(context, "monto", "El monto mínimo es " + numero(reglas.montoMinimo()));
        } else if (monto != null && monto.compareTo(reglas.montoMaximo()) > 0) {
            valido = error(context, "monto", "El monto máximo es " + numero(reglas.montoMaximo()));
        }

        BigDecimal tasa = request.getTasaInteres();
        if (tasa != null && tasa.compareTo(reglas.tasaMinima()) < 0) {
            valido = error(context, "tasaInteres", "La tasa de interés mínima es " + numero(reglas.tasaMinima()) + "%");
        } else if (tasa != null && tasa.compareTo(reglas.tasaMaxima()) > 0) {
            valido = error(context, "tasaInteres", "La tasa de interés máxima es " + numero(reglas.tasaMaxima()) + "%");
        }

        Integer plazo = request.getPlazo();
        if (plazo != null && plazo < reglas.plazoMinimo()) {
            valido = error(context, "plazo", "El plazo mínimo es " + cuotas(reglas.plazoMinimo()));
        } else if (plazo != null && plazo > reglas.plazoMaximo()) {
            valido = error(context, "plazo", "El plazo máximo es " + cuotas(reglas.plazoMaximo()));
        }

        Integer diasGracia = request.getDiasGracia();
        if (diasGracia != null && diasGracia > reglas.diasGraciaMaximo()) {
            valido = error(context, "diasGracia", "Los días de gracia no pueden exceder " + reglas.diasGraciaMaximo());
        }

        LocalDate fechaInicio = request.getFechaInicio();
        LocalDate hoy = LocalDate.now(clock);
        if (!request.esEnCurso()) {
            if (fechaInicio != null && fechaInicio.isBefore(hoy)) {
                valido = error(context, "fechaInicio", "La fecha de primer cobro no puede ser anterior a hoy");
            }
            if ((request.getCuotasCobradas() != null && request.getCuotasCobradas() > 0) || request.getPagoParcial() != null) {
                valido = error(context, "cuotasCobradas", "Lo ya cobrado se carga solo en un préstamo en curso");
            }
            return valido;
        }
        if (fechaInicio != null && fechaInicio.isBefore(hoy.minusYears(ANIOS_EN_CURSO))) {
            valido = error(context, "fechaInicio",
                    "La fecha de primer cobro de un préstamo en curso puede ser de hasta " + ANIOS_EN_CURSO + " años atrás");
        }
        Integer cobradas = request.getCuotasCobradas();
        if (cobradas == null) {
            valido = error(context, "cuotasCobradas", "Indicá cuántas cuotas ya se cobraron (puede ser 0)");
        } else if (plazo != null && cobradas >= plazo) {
            valido = error(context, "cuotasCobradas",
                    "Las cuotas cobradas tienen que ser menos que el total: si ya cobró todas, no hace falta cargarlo");
        }
        return valido;
    }

    /** Hasta cuántos años atrás puede ser el primer cobro de un préstamo en curso (evita fechas mal tipeadas). */
    static final int ANIOS_EN_CURSO = 3;

    private static boolean error(ConstraintValidatorContext context, String campo, String mensaje) {
        // Los mensajes no llevan datos del usuario, solo valores de configuración: no hay interpolación peligrosa.
        context.buildConstraintViolationWithTemplate(mensaje).addPropertyNode(campo).addConstraintViolation();
        return false;
    }

    /** 1000 → "1,000"; 0.1 → "0.1" (mismo formato que los mensajes anteriores). */
    private static String numero(BigDecimal valor) {
        return new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.US)).format(valor);
    }

    private static String cuotas(int cantidad) {
        return cantidad + (cantidad == 1 ? " cuota" : " cuotas");
    }
}
