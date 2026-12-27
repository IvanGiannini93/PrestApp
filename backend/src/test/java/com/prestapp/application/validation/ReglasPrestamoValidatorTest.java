package com.prestapp.application.validation;

import com.prestapp.application.config.ReglasPrestamo;
import com.prestapp.application.dto.request.PrestamoRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorFactory;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Reglas de préstamo con la configuración por defecto: mismos mensajes que antes (cuando estaban fijas en el DTO),
 * y "hoy" tomado del reloj.
 */
class ReglasPrestamoValidatorTest {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate HOY = LocalDate.of(2026, 3, 10);
    private static final ReglasPrestamo POR_DEFECTO = new ReglasPrestamo(new BigDecimal("1000"),
            new BigDecimal("10000000"), new BigDecimal("0.1"), new BigDecimal("100"), 1, 365, 30);

    private final Validator validator = validador(POR_DEFECTO);

    @Test
    void unPedidoDentroDeLasReglasEsValido() {
        assertThat(errores(pedido("5000", "10", 12, 0, HOY))).isEmpty();
    }

    @Test
    void losLimitesSonInclusivos() {
        assertThat(errores(pedido("1000", "0.1", 1, 30, HOY))).isEmpty();
        assertThat(errores(pedido("10000000", "100", 365, 0, HOY))).isEmpty();
    }

    @Test
    void mensajesPorDebajoDelMinimo() {
        assertThat(errores(pedido("999.99", "0.05", 0, 0, HOY))).containsExactlyInAnyOrder(
                "monto: El monto mínimo es 1,000",
                "tasaInteres: La tasa de interés mínima es 0.1%",
                "plazo: El plazo mínimo es 1 cuota");
    }

    @Test
    void mensajesPorEncimaDelMaximo() {
        assertThat(errores(pedido("10000000.01", "100.01", 366, 31, HOY))).containsExactlyInAnyOrder(
                "monto: El monto máximo es 10,000,000",
                "tasaInteres: La tasa de interés máxima es 100%",
                "plazo: El plazo máximo es 365 cuotas",
                "diasGracia: Los días de gracia no pueden exceder 30");
    }

    @Test
    void laFechaDePrimerCobroSeComparaConElDiaDelReloj() {
        assertThat(errores(pedido("5000", "10", 12, 0, HOY.minusDays(1))))
                .containsExactly("fechaInicio: La fecha de primer cobro no puede ser anterior a hoy");
    }

    @Test
    void unPrestamoEnCursoAdmiteUnPrimerCobroPasadoHastaTresAnios() {
        assertThat(errores(enCurso(pedido("5000", "10", 12, 0, HOY.minusYears(1)), 2, null))).isEmpty();
        assertThat(errores(enCurso(pedido("5000", "10", 12, 0, HOY.minusYears(3)), 0, null))).isEmpty();
        assertThat(errores(enCurso(pedido("5000", "10", 12, 0, HOY.minusYears(3).minusDays(1)), 0, null)))
                .containsExactly("fechaInicio: La fecha de primer cobro de un préstamo en curso puede ser de hasta 3 años atrás");
    }

    @Test
    void unPrestamoEnCursoNecesitaMenosCuotasCobradasQueElTotal() {
        assertThat(errores(enCurso(pedido("5000", "10", 12, 0, HOY.minusMonths(2)), null, null)))
                .containsExactly("cuotasCobradas: Indicá cuántas cuotas ya se cobraron (puede ser 0)");
        assertThat(errores(enCurso(pedido("5000", "10", 12, 0, HOY.minusMonths(2)), 12, null))).containsExactly(
                "cuotasCobradas: Las cuotas cobradas tienen que ser menos que el total: si ya cobró todas, no hace falta cargarlo");
    }

    @Test
    void loYaCobradoSoloSeCargaEnUnPrestamoEnCurso() {
        PrestamoRequest nuevo = pedido("5000", "10", 12, 0, HOY);
        nuevo.setCuotasCobradas(2);
        assertThat(errores(nuevo)).containsExactly("cuotasCobradas: Lo ya cobrado se carga solo en un préstamo en curso");
    }

    @Test
    void conOtraConfiguracionCambianLosLimitesYLosMensajes() {
        ReglasPrestamo propias = new ReglasPrestamo(new BigDecimal("500"), new BigDecimal("50000"),
                new BigDecimal("1"), new BigDecimal("50"), 2, 24, 10);
        assertThat(errores(validador(propias), pedido("60000", "60", 1, 11, HOY))).containsExactlyInAnyOrder(
                "monto: El monto máximo es 50,000",
                "tasaInteres: La tasa de interés máxima es 50%",
                "plazo: El plazo mínimo es 2 cuotas",
                "diasGracia: Los días de gracia no pueden exceder 10");
    }

    @Test
    void unaConfiguracionConMinimoMayorAlMaximoNoSeAcepta() {
        assertThatThrownBy(() -> new ReglasPrestamo(new BigDecimal("2000"), new BigDecimal("1000"),
                new BigDecimal("0.1"), new BigDecimal("100"), 1, 365, 30))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("monto-minimo");
    }

    private List<String> errores(PrestamoRequest request) {
        return errores(validator, request);
    }

    private static List<String> errores(Validator validator, PrestamoRequest request) {
        Set<ConstraintViolation<PrestamoRequest>> violaciones = validator.validate(request);
        return violaciones.stream().map(v -> v.getPropertyPath() + ": " + v.getMessage()).toList();
    }

    private static PrestamoRequest pedido(String monto, String tasa, int plazo, int diasGracia, LocalDate inicio) {
        return new PrestamoRequest(1L, new BigDecimal(monto), new BigDecimal(tasa), plazo, "SEMANAL", inicio, diasGracia,
                null, null, null);
    }

    private static PrestamoRequest enCurso(PrestamoRequest request, Integer cobradas, BigDecimal parcial) {
        request.setEnCurso(true);
        request.setCuotasCobradas(cobradas);
        request.setPagoParcial(parcial);
        return request;
    }

    /** Validador de Bean Validation que crea {@link ReglasPrestamoValidator} con las reglas y un reloj fijo. */
    private static Validator validador(ReglasPrestamo reglas) {
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZONA).plusHours(12).toInstant(), ZONA);
        ConstraintValidatorFactory porDefecto = Validation.buildDefaultValidatorFactory().getConstraintValidatorFactory();
        ConstraintValidatorFactory fabrica = new ConstraintValidatorFactory() {
            @Override
            @SuppressWarnings("unchecked")
            public <T extends ConstraintValidator<?, ?>> T getInstance(Class<T> tipo) {
                if (tipo == ReglasPrestamoValidator.class) {
                    return (T) new ReglasPrestamoValidator(() -> reglas, reloj);
                }
                return porDefecto.getInstance(tipo);
            }

            @Override
            public void releaseInstance(ConstraintValidator<?, ?> instancia) {
            }
        };
        return Validation.byDefaultProvider().configure().constraintValidatorFactory(fabrica)
                .buildValidatorFactory().getValidator();
    }
}
