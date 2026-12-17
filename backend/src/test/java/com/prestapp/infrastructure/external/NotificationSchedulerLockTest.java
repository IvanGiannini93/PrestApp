package com.prestapp.infrastructure.external;

import com.prestapp.IntegrationTest;
import com.prestapp.application.usecase.MoraUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ShedLock: dos ejecuciones simultáneas del job de mora (como dos instancias del backend) procesan una sola vez.
 */
@IntegrationTest
class NotificationSchedulerLockTest {

    @Autowired
    private NotificationScheduler scheduler;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private MoraUseCase moraUseCase;

    @Test
    void dosEjecucionesSimultaneasDelJobDeMoraProcesanUnaSolaVez() throws Exception {
        jdbcTemplate.update("DELETE FROM shedlock WHERE name = 'detectarMora'");
        clearInvocations(moraUseCase);
        // Una pasada llama a la mora una vez por prestamista activo; dos pasadas simultáneas, el doble.
        int activos = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM prestamistas WHERE estado = 'ACTIVO'", Integer.class);
        when(moraUseCase.actualizarMora(any(LocalDate.class))).thenAnswer(inv -> {
            Thread.sleep(1500);
            return 0;
        });

        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> a = pool.submit(() -> esperarYCorrer(largada));
            Future<?> b = pool.submit(() -> esperarYCorrer(largada));
            largada.countDown();
            a.get();
            b.get();
        } finally {
            pool.shutdown();
        }

        verify(moraUseCase, times(activos)).actualizarMora(any(LocalDate.class));
    }

    private void esperarYCorrer(CountDownLatch largada) {
        try {
            largada.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        scheduler.detectarMora();
    }
}
