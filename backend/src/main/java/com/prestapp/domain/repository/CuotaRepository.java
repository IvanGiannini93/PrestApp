package com.prestapp.domain.repository;

import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.enums.EstadoCuota;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Interfaz de repositorio para la entidad {@link Cuota}.
 * <p>
 * Define las operaciones de persistencia necesarias para la gestión
 * de cuotas del sistema.
 * </p>
 */
public interface CuotaRepository {

    /**
     * Busca una cuota por su ID.
     *
     * @param id identificador de la cuota
     * @return Optional con la cuota encontrada o vacía si no existe
     */
    Optional<Cuota> findById(Long id);

    /**
     * Persiste una cuota en la base de datos.
     *
     * @param cuota entidad a guardar
     * @return cuota persistida con ID generado
     */
    Cuota save(Cuota cuota);

    /**
     * Persiste una lista de cuotas en la base de datos.
     *
     * @param cuotas lista de entidades a guardar
     * @param <S> tipo de cuota
     * @return lista de cuotas persistidas
     */
    <S extends Cuota> List<S> saveAll(Iterable<S> cuotas);

    /**
     * Obtiene las cuotas de un préstamo filtradas por estado.
     *
     * @param prestamoId ID del préstamo
     * @param estado estado de la cuota
     * @return lista de cuotas con el estado indicado
     */
    List<Cuota> findByPrestamoIdAndEstado(Long prestamoId, EstadoCuota estado);

    /**
     * Obtiene todas las cuotas de un préstamo.
     *
     * @param prestamoId ID del préstamo
     * @return lista de cuotas del préstamo
     */
    List<Cuota> findByPrestamoId(Long prestamoId);

    /**
     * Obtiene cuotas pendientes con fecha de vencimiento en una fecha específica.
     *
     * @param fechaVencimiento fecha de vencimiento a buscar
     * @param estado estado de la cuota
     * @return lista de cuotas que vencen en esa fecha
     */
    List<Cuota> findByFechaVencimientoAndEstado(LocalDate fechaVencimiento, EstadoCuota estado);

    /**
     * Obtiene cuotas pendientes cuya fecha de vencimiento ya pasó.
     *
     * @param fecha fecha de referencia
     * @param estado estado actual de las cuotas
     * @return lista de cuotas vencidas
     */
    List<Cuota> findByFechaVencimientoBeforeAndEstado(LocalDate fecha, EstadoCuota estado);

    /**
     * Próximas cuotas impagas de préstamos vigentes (activos o en mora), con préstamo y cliente cargados.
     *
     * @param desde    primera fecha de vencimiento incluida
     * @param pageable cantidad máxima (orden: fecha de vencimiento, después id)
     * @return cuotas ordenadas por vencimiento
     */
    List<Cuota> findProximasAVencer(LocalDate desde, Pageable pageable);

    /**
     * Préstamos vigentes con cuotas en mora, agrupados: el de la cuota más vieja primero.
     *
     * @param pageable página
     * @return atraso de cada préstamo
     */
    Page<AtrasoDePrestamo> findAtrasos(Pageable pageable);

    /**
     * @return suma de todas las cuotas en mora de préstamos vigentes
     */
    BigDecimal totalEnMora();

    /**
     * Cuotas en mora de unos préstamos, con préstamo y cliente, por vencimiento.
     *
     * @param prestamoIds préstamos
     * @return sus cuotas en mora
     */
    List<Cuota> findEnMoraDePrestamos(Collection<Long> prestamoIds);

    /**
     * Busca una cuota bloqueando su fila hasta el fin de la transacción (SELECT ... FOR UPDATE).
     *
     * @param id ID de la cuota
     * @return la cuota, si existe
     */
    Optional<Cuota> findByIdParaActualizar(Long id);

    /**
     * Devuelve el ID del préstamo al que pertenece una cuota, sin cargar entidades.
     *
     * @param cuotaId ID de la cuota
     * @return ID del préstamo, si la cuota existe
     */
    Optional<Long> findPrestamoIdByCuotaId(Long cuotaId);

}
