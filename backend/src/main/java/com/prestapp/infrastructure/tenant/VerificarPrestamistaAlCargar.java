package com.prestapp.infrastructure.tenant;

import com.prestapp.domain.model.PerteneceAPrestamista;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.event.spi.PostLoadEvent;
import org.hibernate.event.spi.PostLoadEventListener;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Control de respaldo del filtro por prestamista: si una carga que el filtro no cubre (por ejemplo, por id con
 * {@code EntityManager.find} o una relación) trae una entidad de otro prestamista, la operación falla.
 * <p>
 * Los repositorios buscan por id con consultas, que sí se filtran (y responden 404); esto es para lo que se escape.
 * </p>
 */
@Component
@RequiredArgsConstructor
public class VerificarPrestamistaAlCargar implements PostLoadEventListener {

    private final EntityManagerFactory entityManagerFactory;

    /**
     * Se registra en Hibernate como listener de carga.
     */
    @PostConstruct
    void registrar() {
        entityManagerFactory.unwrap(SessionFactoryImplementor.class)
                .getServiceRegistry()
                .requireService(EventListenerRegistry.class)
                .appendListeners(EventType.POST_LOAD, this);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onPostLoad(PostLoadEvent event) {
        if (!(event.getEntity() instanceof PerteneceAPrestamista entidad)) {
            return;
        }
        Object tenant = event.getSession().getTenantIdentifierValue();
        if (tenant instanceof Long prestamistaSesion && prestamistaSesion != ContextoPrestamista.PLATAFORMA
                && !Objects.equals(prestamistaSesion, entidad.getPrestamistaId())) {
            throw new IllegalStateException("Se cargó " + event.getEntity().getClass().getSimpleName()
                    + " de otro prestamista en una sesión del prestamista " + prestamistaSesion);
        }
    }
}
