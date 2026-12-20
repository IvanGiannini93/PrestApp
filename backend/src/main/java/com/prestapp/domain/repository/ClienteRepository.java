package com.prestapp.domain.repository;

import com.prestapp.domain.model.Cliente;

import java.util.List;
import java.util.Optional;

/**
 * Interfaz de repositorio para la entidad {@link Cliente}.
 * <p>
 * Define las operaciones de persistencia necesarias para la gestión
 * de clientes del sistema.
 * </p>
 */
public interface ClienteRepository {

    /**
     * Obtiene todos los clientes registrados.
     *
     * @return lista de clientes
     */
    List<Cliente> findAll();

    /**
     * Obtiene clientes con paginación.
     *
     * @param pageable configuración de paginación
     * @return página de clientes
     */
    org.springframework.data.domain.Page<Cliente> findAll(org.springframework.data.domain.Pageable pageable);

    /**
     * Busca un cliente por su ID.
     *
     * @param id identificador del cliente
     * @return Optional con el cliente encontrado o vacío si no existe
     */
    Optional<Cliente> findById(Long id);

    /**
     * Persiste un cliente en la base de datos.
     *
     * @param cliente entidad a guardar
     * @return cliente persistido con ID generado
     */
    Cliente save(Cliente cliente);

    /**
     * Verifica si el prestamista ya tiene un cliente con el documento dado.
     *
     * @param prestamistaId prestamista dueño
     * @param documento     número de documento
     * @return true si existe, false en caso contrario
     */
    boolean existsByPrestamistaIdAndDocumento(Long prestamistaId, String documento);

    /**
     * Verifica si el prestamista ya tiene un cliente con el email dado.
     *
     * @param prestamistaId prestamista dueño
     * @param email         correo electrónico
     * @return true si existe, false en caso contrario
     */
    boolean existsByPrestamistaIdAndEmail(Long prestamistaId, String email);

    /**
     * @param prestamistaId prestamista
     * @param documento     documento
     * @param id            cliente a excluir (el que se edita)
     * @return si otro cliente del prestamista ya tiene ese documento
     */
    boolean existsByPrestamistaIdAndDocumentoAndIdNot(Long prestamistaId, String documento, Long id);

    /**
     * @param prestamistaId prestamista
     * @param email         email
     * @param id            cliente a excluir (el que se edita)
     * @return si otro cliente del prestamista ya tiene ese email
     */
    boolean existsByPrestamistaIdAndEmailAndIdNot(Long prestamistaId, String email, Long id);
}
