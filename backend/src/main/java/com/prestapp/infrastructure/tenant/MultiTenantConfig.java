package com.prestapp.infrastructure.tenant;

import com.prestapp.application.tenant.OperacionDePlataforma;
import org.aopalliance.intercept.MethodInterceptor;
import org.hibernate.cfg.AvailableSettings;
import org.springframework.aop.Advisor;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.core.Ordered;

/**
 * Multi-tenant por discriminador: Hibernate filtra las entidades con {@code @TenantId} por el prestamista que
 * resuelve {@link PrestamistaTenantResolver}.
 */
@Configuration
public class MultiTenantConfig {

    /**
     * Registra en Hibernate el resolver del prestamista y el control que corta el SQL sin prestamista.
     *
     * @param resolver resolver del prestamista actual
     * @return customizer de las propiedades de Hibernate
     */
    @Bean
    HibernatePropertiesCustomizer prestamistaTenantResolverCustomizer(PrestamistaTenantResolver resolver) {
        return propiedades -> {
            propiedades.put(AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, resolver);
            propiedades.put(AvailableSettings.STATEMENT_INSPECTOR, new ExigirPrestamistaStatementInspector());
        };
    }

    /**
     * Abre el contexto de plataforma alrededor de los métodos {@link OperacionDePlataforma}. Va primero
     * (máxima precedencia), afuera de {@code @Transactional}: Hibernate resuelve el prestamista al abrir la sesión.
     *
     * @return advisor de infraestructura (lo toma el mismo auto-proxy que {@code @Transactional})
     */
    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static Advisor operacionDePlataformaAdvisor() {
        MethodInterceptor enPlataforma = invocacion -> {
            try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.plataforma()) {
                return invocacion.proceed();
            }
        };
        DefaultPointcutAdvisor advisor = new DefaultPointcutAdvisor(
                new AnnotationMatchingPointcut(null, OperacionDePlataforma.class, true), enPlataforma);
        advisor.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return advisor;
    }
}
