package com.prestapp.infrastructure.tenant;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * Prestamista explícito del hilo actual, para lo que corre fuera de un request autenticado (filtro JWT, jobs,
 * inicialización, login). En un request autenticado manda el prestamista del token.
 * <p>
 * Se abre con try-with-resources y se puede anidar: al cerrar, vuelve el contexto anterior.
 * <pre>{@code
 * try (var ambito = ContextoPrestamista.de(prestamistaId)) { ... }
 * try (var ambito = ContextoPrestamista.plataforma()) { ... }   // todos los prestamistas
 * }</pre>
 */
public final class ContextoPrestamista {

    /** Identificador del contexto de plataforma: ve y escribe en todos los prestamistas (los ids reales empiezan en 1). */
    public static final long PLATAFORMA = 0L;

    private static final ThreadLocal<Deque<Long>> PILA = ThreadLocal.withInitial(ArrayDeque::new);

    private ContextoPrestamista() {
    }

    /**
     * Ámbito abierto; al cerrarlo vuelve el contexto anterior.
     */
    public interface Ambito extends AutoCloseable {
        @Override
        void close();
    }

    /**
     * @param prestamistaId prestamista con el que se lee y escribe hasta cerrar el ámbito
     * @return ámbito a cerrar
     */
    public static Ambito de(long prestamistaId) {
        Deque<Long> pila = PILA.get();
        pila.push(prestamistaId);
        return () -> {
            pila.pop();
            if (pila.isEmpty()) {
                PILA.remove();
            }
        };
    }

    /**
     * @return ámbito de plataforma (sin filtro por prestamista), a cerrar
     */
    public static Ambito plataforma() {
        return de(PLATAFORMA);
    }

    /**
     * @return el prestamista explícito vigente en el hilo, si hay uno
     */
    public static Optional<Long> actual() {
        Deque<Long> pila = PILA.get();
        Optional<Long> actual = Optional.ofNullable(pila.peek());
        if (pila.isEmpty()) {
            PILA.remove();
        }
        return actual;
    }
}
