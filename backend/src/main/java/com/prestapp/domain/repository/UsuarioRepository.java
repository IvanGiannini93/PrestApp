package com.prestapp.domain.repository;

import java.util.Collection;
import com.prestapp.domain.model.Usuario;

import java.util.List;
import java.util.Optional;

/**
 * Interfaz de repositorio para la entidad {@link Usuario}.
 * <p>
 * Define las operaciones de persistencia necesarias para la gestión
 * de usuarios. La implementación concreta reside en la capa de infraestructura.
 * </p>
 */
public interface UsuarioRepository {

    /**
     * Persiste un usuario en la base de datos.
     *
     * @param usuario entidad a guardar
     * @return usuario persistido con ID generado
     */
    Usuario save(Usuario usuario);

    /**
     * Busca un usuario de un prestamista por su nombre de usuario (único dentro del prestamista).
     *
     * @param prestamistaId prestamista del usuario
     * @param username      nombre de usuario
     * @return el usuario, si existe
     */
    Optional<Usuario> findByPrestamistaIdAndUsername(Long prestamistaId, String username);

    /**
     * Verifica si el prestamista ya tiene un usuario con el nombre de usuario dado.
     *
     * @param prestamistaId prestamista del usuario
     * @param username      nombre de usuario a verificar
     * @return true si existe, false en caso contrario
     */
    boolean existsByPrestamistaIdAndUsername(Long prestamistaId, String username);

    /**
     * Busca un usuario por su ID.
     *
     * @param id identificador del usuario
     * @return usuario encontrado o vacío
     */
    Optional<Usuario> findById(Long id);

    /**
     * @param prestamistaId prestamista
     * @param clienteId     cliente
     * @return el usuario del cliente, si tiene
     */
    Optional<Usuario> findByPrestamistaIdAndClienteId(Long prestamistaId, Long clienteId);

    /**
     * El superadmin (sin prestamista) con ese usuario. Necesita el contexto de plataforma.
     *
     * @param username usuario
     * @return el superadmin, si existe
     */
    Optional<Usuario> findSuperadmin(String username);

    /**
     * Crea el superadmin. Va por SQL y no por {@code save}: Hibernate le pondría el prestamista del contexto
     * ({@code @TenantId}) y el superadmin no tiene ninguno. Necesita el contexto de plataforma.
     *
     * @param username     usuario
     * @param passwordHash contraseña ya codificada
     */
    void crearSuperadmin(String username, String passwordHash);

    /**
     * Los admins de un prestamista, del más antiguo al más nuevo.
     *
     * @param prestamistaId prestamista
     * @return sus usuarios ADMIN
     */
    List<Usuario> findAdmins(Long prestamistaId);

    /**
     * Usuarios de varios clientes de una vez (para el estado de acceso de un listado).
     *
     * @param clienteIds clientes
     * @return sus usuarios (los que tienen), en el prestamista del contexto
     */
    List<Usuario> findByClienteIdIn(Collection<Long> clienteIds);
}
