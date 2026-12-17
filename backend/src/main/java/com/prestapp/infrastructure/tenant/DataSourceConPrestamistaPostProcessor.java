package com.prestapp.infrastructure.tenant;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * Envuelve el {@link DataSource} de la aplicación con {@link DataSourceConPrestamista}. Flyway no pasa por acá:
 * usa su propia conexión con el usuario dueño.
 */
@Component
public class DataSourceConPrestamistaPostProcessor implements BeanPostProcessor {

    /**
     * {@inheritDoc}
     */
    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof DataSource dataSource && !(bean instanceof DataSourceConPrestamista)) {
            return new DataSourceConPrestamista(dataSource);
        }
        return bean;
    }
}
