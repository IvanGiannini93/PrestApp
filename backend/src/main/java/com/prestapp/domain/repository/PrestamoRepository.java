package com.prestapp.domain.repository;

import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Interfaz de repositorio para la entidad {@link Prestamo}.
 * <p>
 * Define las operaciones de persistencia necesarias para la gestión
 * de préstamos del sistema.
 * </p>
 */
public interface PrestamoRepository {

    /**
     * Obtiene préstamos paginados filtrados por estado.
     *
     * @param estado estado del préstamo a filtrar
     * @param pageable configuración de paginación
     * @return página de préstamos
     */
    Page<Prestamo> findByEstado(EstadoPrestamo estado, Pageable pageable);

    /**
     * Busca préstamos por estado y por un término sobre el cliente, del más nuevo al más viejo o por próximo
     * vencimiento. Cada patrón es un {@code LIKE} ya armado (con {@code %} y con la barra invertida como carácter de
     * escape); si los dos están vacíos, no filtra.
     *
     * @param todosLosEstados  si es true, se ignora {@code estado}
     * @param estado           estado a filtrar
     * @param patron           patrón en minúsculas y sin tildes sobre «nombre apellido razón social documento» del cliente
     *                         (sin tildes ni mayúsculas del lado de la base)
     * @param digitos          patrón sobre el documento (solo dígitos); vacío si el término no tiene dígitos
     * @param porVencimiento   si es true, por la próxima cuota impaga (los que no tienen, al final); si no, recientes
     * @param pageable         paginación
     * @return página de préstamos
     */
    Page<Prestamo> buscar(boolean todosLosEstados, EstadoPrestamo estado, String patron, String digitos,
                          boolean porVencimiento, Pageable pageable);

    /**
     * Busca un préstamo por su ID.
     *
     * @param id identificador del préstamo
     * @return Optional con el préstamo encontrado o vacío si no existe
     */
    Optional<Prestamo> findById(Long id);

    /**
     * Persiste un préstamo en la base de datos.
     *
     * @param prestamo entidad a guardar
     * @return préstamo persistido con ID generado
     */
    Prestamo save(Prestamo prestamo);

    /**
     * Obtiene los préstamos de un cliente filtrados por estado.
     *
     * @param clienteId ID del cliente
     * @param estado estado del préstamo
     * @return lista de préstamos del cliente con el estado indicado
     */
    List<Prestamo> findByClienteIdAndEstado(Long clienteId, EstadoPrestamo estado);

    /**
     * Busca los préstamos de un cliente que estén en alguno de los estados dados.
     *
     * @param clienteId ID del cliente
     * @param estados   estados aceptados
     * @return préstamos del cliente en esos estados
     */
    List<Prestamo> findByClienteIdAndEstadoIn(Long clienteId, Collection<EstadoPrestamo> estados);

    /**
     * Obtiene todos los préstamos de un cliente.
     *
     * @param clienteId ID del cliente
     * @return lista de préstamos del cliente
     */
    List<Prestamo> findByClienteId(Long clienteId);

    /**
     * Obtiene todos los préstamos con un estado específico.
     *
     * @param estado estado del préstamo
     * @return lista de préstamos con ese estado
     */
    List<Prestamo> findAllByEstado(EstadoPrestamo estado);

    /**
     * Obtiene todos los préstamos con paginación.
     *
     * @param pageable configuración de paginación
     * @return página de préstamos
     */
    Page<Prestamo> findAll(Pageable pageable);

    /**
     * Busca un préstamo bloqueando su fila hasta el fin de la transacción (SELECT ... FOR UPDATE).
     *
     * @param id ID del préstamo
     * @return el préstamo, si existe
     */
    Optional<Prestamo> findByIdParaActualizar(Long id);
}
