package com.isil.pe.revision;

import com.isil.pe.revision.dto.PedidoRevisionDto;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Acceso JDBC a la revisión de pedidos (núcleo de la PA4 migrado a pedidos-service).
 *
 * <p>Todas las sentencias usan parámetros con nombre: ningún valor del usuario se
 * concatena en el SQL. Este repositorio no abre ni confirma transacciones; eso lo
 * decide {@link PedidoRevisionService}.</p>
 */
@Repository
public class PedidoRevisionJdbcRepository {

  private final NamedParameterJdbcTemplate jdbcTemplate;

  public PedidoRevisionJdbcRepository(NamedParameterJdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * Marca el pedido como revisado solo si todavía está pendiente (actualización condicional).
   *
   * @return 1 si se actualizó; 0 si el pedido no existe o ya estaba revisado
   */
  public int marcarComoRevisado(long pedidoId) {
    String sql = """
        UPDATE pedido
        SET revisado = TRUE
        WHERE id = :pedidoId
          AND revisado = FALSE
        """;
    return jdbcTemplate.update(sql, new MapSqlParameterSource("pedidoId", pedidoId));
  }

  /**
   * Registra la trazabilidad de la revisión.
   *
   * @return id generado para la fila de pedido_revision
   */
  public long insertarRevision(long pedidoId, String observacion, LocalDateTime fechaRevision) {
    String sql = """
        INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision)
        VALUES (:pedidoId, :observacion, :fechaRevision)
        """;
    MapSqlParameterSource parametros = new MapSqlParameterSource()
        .addValue("pedidoId", pedidoId)
        .addValue("observacion", observacion)
        .addValue("fechaRevision", fechaRevision);

    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(sql, parametros, keyHolder, new String[] {"id"});
    Number id = keyHolder.getKey();
    return id == null ? 0L : id.longValue();
  }

  /**
   * Sirve para distinguir "no existe" (404) de "ya revisado" (409).
   */
  public boolean existePedido(long pedidoId) {
    Integer total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM pedido WHERE id = :pedidoId",
        new MapSqlParameterSource("pedidoId", pedidoId), Integer.class);
    return total != null && total > 0;
  }

  /**
   * Lista pedidos con su revisión. Con estado null devuelve todos.
   */
  public List<PedidoRevisionDto> listar(EstadoRevision estado) {
    StringBuilder sql = new StringBuilder("""
        SELECT p.id, p.cliente, p.producto_codigo, p.total, p.revisado,
               r.observacion, r.fecha_revision
        FROM pedido p
        LEFT JOIN pedido_revision r ON r.pedido_id = p.id
        """);
    MapSqlParameterSource parametros = new MapSqlParameterSource();
    if (estado != null) {
      sql.append("WHERE p.revisado = :revisado\n");
      parametros.addValue("revisado", estado.esRevisado());
    }
    sql.append("ORDER BY p.id DESC");

    return jdbcTemplate.query(sql.toString(), parametros, (rs, fila) -> new PedidoRevisionDto(
        rs.getLong("id"),
        rs.getString("cliente"),
        rs.getString("producto_codigo"),
        rs.getBigDecimal("total"),
        rs.getBoolean("revisado"),
        rs.getString("observacion"),
        rs.getTimestamp("fecha_revision") == null
            ? null : rs.getTimestamp("fecha_revision").toLocalDateTime()));
  }
}
