package com.prestapp;

import com.prestapp.infrastructure.tenant.ContextoPrestamista;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Abre el contexto de plataforma en el hilo de cada test de integración, para que el código del test use los
 * repositorios directamente (preparar datos, verificar la base) sin filtro por prestamista.
 * <p>
 * Los requests de {@code MockMvc} con un token siguen filtrados: manda el prestamista del usuario autenticado.
 * Para probar sin ningún contexto, anotar la clase con {@link SinContextoPorDefecto}.
 * </p>
 */
public class ContextoPlataformaEnTests implements BeforeEachCallback, AfterEachCallback {

    private static final ExtensionContext.Namespace NS = ExtensionContext.Namespace.create(ContextoPlataformaEnTests.class);

    @Override
    public void beforeEach(ExtensionContext context) {
        if (!context.getRequiredTestClass().isAnnotationPresent(SinContextoPorDefecto.class)) {
            context.getStore(NS).put("ambito", ContextoPrestamista.plataforma());
        }
    }

    @Override
    public void afterEach(ExtensionContext context) {
        ContextoPrestamista.Ambito ambito = context.getStore(NS).remove("ambito", ContextoPrestamista.Ambito.class);
        if (ambito != null) {
            ambito.close();
        }
    }
}
