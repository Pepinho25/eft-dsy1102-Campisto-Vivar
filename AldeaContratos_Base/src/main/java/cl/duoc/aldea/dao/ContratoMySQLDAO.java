package cl.duoc.aldea.dao;

import cl.duoc.aldea.config.ConexionBD;
import cl.duoc.aldea.model.Contrato;
import cl.duoc.aldea.model.ContratoConstruccion;
import cl.duoc.aldea.model.ContratoRecoleccion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Implementación concreta del DAO sobre MySQL/MariaDB.
// ✔ ENTREGADO: listar() como EJEMPLO MODELO (try-with-resources + PreparedStatement + ciclo).
// ⛏ MISIÓN 3: crearDesdeFila(), guardar() y completar(), siguiendo el mismo estilo.
//   Reglas: solo "?" (nunca concatenar valores), try-with-resources, revisar filas afectadas,
//   y transformar SQLException en PersistenciaException con un mensaje claro.
public class ContratoMySQLDAO implements ContratoDAO {

    private static final String SQL_LISTAR =
            "SELECT id, codigo, descripcion, tipo, unidades, recompensa_base, completado "
            + "FROM contratos ORDER BY id";

    // ✔ EJEMPLO ENTREGADO: lee todas las filas y crea un objeto por fila.
    @Override
    public List<Contrato> listar() {
        List<Contrato> contratos = new ArrayList<>();
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                contratos.add(crearDesdeFila(rs));
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al listar contratos: " + e.getMessage(), e);
        }
        return contratos;
    }

    // ⛏ MISIÓN 3 · INSERT de 6 columnas (codigo, descripcion, tipo, unidades, recompensa_base, completado)
    //   con 6 marcadores "?". Asigna cada "?" en orden y verifica que executeUpdate() devuelva 1.

    private static final String SQL_GUARDAR = "INSERT INTO contratos(codigo, descripcion, tipo, unidades, recompensa_base, completado) VALUES (?, ?, ?, ?, ?, ?)";

    @Override
    public void guardar(Contrato contrato) {
        try (Connection cn = ConexionBD.obtenerConexion();) {
            PreparedStatement ps = cn.prepareStatement(SQL_GUARDAR);
            ps.setString(1, contrato.getCodigo());
            ps.setString(2, contrato.getDescripcion());
            ps.setString(3, contrato.getTipo());
            ps.setInt(4, contrato.getUnidades());
            ps.setInt(5, contrato.getRecompensaBase());
            ps.setBoolean(6, contrato.isCompletado());

            int update = ps.executeUpdate();
            if (update != 1){
                throw new PersistenciaException("Error al guardar contrato: " + contrato.getCodigo());
            }else{
                ResultSet rs = ps.executeQuery();
                crearDesdeFila(rs);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al guardar contrato: " + e.getMessage());
        }
        throw new UnsupportedOperationException("MISIÓN 3 pendiente: ContratoMySQLDAO.guardar()");
    }
    private static final String SQL_UPDATE = "UPDATE contratos SET completado = TRUE WHERE id = ? AND completado = FALSE";

    //
    //
    //
    // ⛏ MISIÓN 3 · UPDATE que pone completado = TRUE para ese, id, SOLO si estaba pendiente.
    //
    //   Si afecta 0 filas → PersistenciaException("El contrato no existe o ya estaba completado.")
    @Override
    public void completar(int id) {
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(SQL_UPDATE)){
            ps.setInt(1,id);
            int filas = ps.executeUpdate();
            if (filas != 1) {
                throw new PersistenciaException("El contrato no existe o ya estaba completado");
            }
            ResultSet rs = ps.executeQuery();
            crearDesdeFila(rs);
        }catch(SQLException e){
            throw new PersistenciaException("No se pudo completar contrato, ERROR: " + e.getMessage());
        }

        throw new UnsupportedOperationException("MISIÓN 3 pendiente: ContratoMySQLDAO.completar()");
    }

    // ⛏ MISIÓN 3 · Lee las 7 columnas de la fila actual y devuelve
    //   new ContratoRecoleccion(...) o new ContratoConstruccion(...) según la columna "tipo"
    //   (usa el constructor de 6 parámetros). Tipo desconocido → PersistenciaException.
    private Contrato crearDesdeFila(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String codigo = rs.getString("codigo");
        String descripcion = rs.getString("descripcion");   // ← nombre exacto de la columna (ver la tabla de columnas de esta misión)
        String tipo = rs.getString("tipo");                 // ← nombre exacto de la columna que dice si es RECOLECCION o CONSTRUCCION
        int unidades = rs.getInt("unidades");               // ← nombre exacto de la columna de la cantidad
        int base = rs.getInt("recompensa_base");            // ← nombre de la columna de la recompensa base (ojo: en SQL lleva guion bajo)
        boolean completado = rs.getBoolean("completado");  // ← nombre de la columna boolean

        if (ContratoRecoleccion.TIPO.equals(tipo)) {
            return new ContratoRecoleccion(id, codigo, descripcion, unidades, base, completado);
        }
        if (ContratoConstruccion.TIPO.equals(tipo)) {   // ← la misma comparación de arriba, pero con la constante TIPO de la otra clase hija
            return new ContratoConstruccion(id,codigo, descripcion,unidades, base, completado);
            // ← crea la OTRA clase hija, pasando los mismos 6 valores que en la línea de Recolección
        }
        throw new PersistenciaException("Tipo desconocido: " + tipo);
    }
}
