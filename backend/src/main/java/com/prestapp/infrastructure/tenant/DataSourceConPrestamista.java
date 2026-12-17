package com.prestapp.infrastructure.tenant;

import org.springframework.jdbc.datasource.DelegatingDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Fija en cada conexión que sale del pool el prestamista vigente ({@code app.prestamista_id}), que es lo que
 * leen las políticas de Row Level Security (V21). Vale para JPA y para el SQL propio por igual.
 * <p>
 * Se fija en cada préstamo de la conexión, siempre: sin prestamista queda vacío (no ve filas), así que una conexión
 * reutilizada nunca arrastra el prestamista de un uso anterior. {@code '0'} es el contexto de plataforma.
 * </p>
 */
public class DataSourceConPrestamista extends DelegatingDataSource {

    private static final String FIJAR = "SELECT set_config('app.prestamista_id', ?, false)";

    /**
     * @param destino pool real de conexiones
     */
    public DataSourceConPrestamista(DataSource destino) {
        super(destino);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Connection getConnection() throws SQLException {
        return conPrestamista(super.getConnection());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return conPrestamista(super.getConnection(username, password));
    }

    private static Connection conPrestamista(Connection conexion) throws SQLException {
        String prestamista = PrestamistaTenantResolver.prestamistaVigente().map(String::valueOf).orElse("");
        try (PreparedStatement fijar = conexion.prepareStatement(FIJAR)) {
            fijar.setString(1, prestamista);
            fijar.execute();
        } catch (SQLException e) {
            conexion.close();
            throw e;
        }
        return conexion;
    }
}
