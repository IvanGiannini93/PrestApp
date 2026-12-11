package com.prestapp.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Pool para los mails que salen en segundo plano ({@code EmailService#enviarDespuesDelCommit}).
 */
@Configuration
public class AsyncMailConfig {

    /**
     * Pool chico y acotado: los mails son pocos y el SMTP es el cuello de botella.
     * Al apagar la app espera hasta 30 s a que terminen los envíos en curso.
     *
     * @return executor de envíos de mail
     */
    @Bean(name = "mailExecutor")
    public ThreadPoolTaskExecutor mailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("mail-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        return executor;
    }
}
