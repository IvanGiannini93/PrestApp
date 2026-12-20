package com.prestapp.application.service;

import com.prestapp.application.config.ConfiguracionDelPrestamista;
import com.prestapp.application.config.ReglasPrestamo;
import com.prestapp.application.config.ReglasVigentes;
import com.prestapp.application.security.CurrentUser;
import com.prestapp.domain.model.ConfiguracionPrestamista;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.repository.ConfiguracionPrestamistaRepository;
import com.prestapp.domain.repository.PrestamistaRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Configuración de cada prestamista, cacheada en memoria (se lee en cada validación y en cada "hoy").
 * <p>
 * La plantilla son los valores de {@code app.*}: {@link ReglasPrestamo} ({@code app.prestamos.*}),
 * {@code app.zona-horaria} y {@code app.mail.firma}. Se copian al crear un prestamista ({@link #crearPorDefecto});
 * un prestamista sin fila (no debería pasar: el arranque las completa) usa la plantilla.
 * </p>
 * <p>
 * La caché es de esta instancia: con varias instancias, un cambio tarda en verse en las otras hasta que se reinician.
 * Hoy la app corre en una sola.
 * </p>
 */
@Slf4j
@Service
public class ConfiguracionPrestamistas implements ReglasVigentes {

    private final ConfiguracionPrestamistaRepository repository;
    private final PrestamistaRepository prestamistaRepository;
    private final CurrentUser currentUser;
    private final ReglasPrestamo plantilla;
    private final ZoneId zonaPorDefecto;
    private final String firmaPorDefecto;
    private final Map<Long, ConfiguracionDelPrestamista> cache = new ConcurrentHashMap<>();

    /**
     * @param repository            configuraciones guardadas
     * @param prestamistaRepository prestamistas (para el nombre visible por defecto)
     * @param currentUser           usuario del pedido
     * @param plantilla             reglas por defecto ({@code app.prestamos.*})
     * @param zonaPorDefecto        zona por defecto ({@code app.zona-horaria})
     * @param firmaPorDefecto       firma por defecto ({@code app.mail.firma})
     */
    public ConfiguracionPrestamistas(ConfiguracionPrestamistaRepository repository,
                                     PrestamistaRepository prestamistaRepository,
                                     CurrentUser currentUser,
                                     ReglasPrestamo plantilla,
                                     @Value("${app.zona-horaria}") String zonaPorDefecto,
                                     @Value("${app.mail.firma:PrestApp}") String firmaPorDefecto) {
        this.repository = repository;
        this.prestamistaRepository = prestamistaRepository;
        this.currentUser = currentUser;
        this.plantilla = plantilla;
        this.zonaPorDefecto = ZoneId.of(zonaPorDefecto);
        this.firmaPorDefecto = firmaPorDefecto;
    }

    /**
     * @param prestamistaId prestamista
     * @return su configuración vigente
     */
    public ConfiguracionDelPrestamista de(long prestamistaId) {
        ConfiguracionDelPrestamista vigente = cache.get(prestamistaId);
        if (vigente == null) {
            vigente = repository.findByPrestamistaId(prestamistaId)
                    .map(ConfiguracionPrestamistas::vigente)
                    .orElseGet(() -> vigente(porDefecto(prestamistaId)));
            cache.put(prestamistaId, vigente);
        }
        return vigente;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ReglasPrestamo actuales() {
        return de(currentUser.prestamistaRequerido()).reglas();
    }

    /**
     * @return zona horaria de la plantilla (la del contexto de plataforma)
     */
    public ZoneId zonaPorDefecto() {
        return zonaPorDefecto;
    }

    /**
     * Crea la configuración de un prestamista con los valores de la plantilla, si todavía no tiene. Corre dentro del
     * contexto del prestamista o de plataforma.
     *
     * @param prestamistaId prestamista
     * @return su configuración (la existente o la nueva)
     */
    public ConfiguracionPrestamista crearPorDefecto(long prestamistaId) {
        return repository.findByPrestamistaId(prestamistaId).orElseGet(() -> {
            ConfiguracionPrestamista nueva = repository.save(porDefecto(prestamistaId));
            olvidar(prestamistaId);
            log.info("Configuración por defecto creada para el prestamista {}", prestamistaId);
            return nueva;
        });
    }

    /**
     * Crea la configuración por defecto de los prestamistas que no tienen (al arrancar; contexto de plataforma).
     */
    public void completarFaltantes() {
        prestamistaRepository.findAll().forEach(prestamista -> crearPorDefecto(prestamista.getId()));
    }

    /**
     * Descarta lo cacheado de un prestamista (después de cambiar su configuración). Dentro de una transacción, lo
     * descarta también al terminarla: mientras no confirma, otro pedido puede leer la fila vieja y volver a
     * cachearla.
     *
     * @param prestamistaId prestamista
     */
    public void olvidar(long prestamistaId) {
        cache.remove(prestamistaId);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    cache.remove(prestamistaId);
                }
            });
        }
    }

    private ConfiguracionPrestamista porDefecto(long prestamistaId) {
        String nombre = prestamistaRepository.findById(prestamistaId).map(Prestamista::getNombre).orElse(firmaPorDefecto);
        return ConfiguracionPrestamista.builder()
                .prestamistaId(prestamistaId)
                .montoMinimo(plantilla.montoMinimo())
                .montoMaximo(plantilla.montoMaximo())
                .tasaMinima(plantilla.tasaMinima())
                .tasaMaxima(plantilla.tasaMaxima())
                .plazoMinimo(plantilla.plazoMinimo())
                .plazoMaximo(plantilla.plazoMaximo())
                .diasGraciaMaximo(plantilla.diasGraciaMaximo())
                .zonaHoraria(zonaPorDefecto.getId())
                .nombreVisible(nombre)
                .firmaMails(firmaPorDefecto)
                .build();
    }

    private static ConfiguracionDelPrestamista vigente(ConfiguracionPrestamista c) {
        return new ConfiguracionDelPrestamista(
                new ReglasPrestamo(c.getMontoMinimo(), c.getMontoMaximo(), c.getTasaMinima(), c.getTasaMaxima(),
                        c.getPlazoMinimo(), c.getPlazoMaximo(), c.getDiasGraciaMaximo()),
                ZoneId.of(c.getZonaHoraria()), c.getNombreVisible(), c.getFirmaMails(), c.getColorMarca());
    }
}
