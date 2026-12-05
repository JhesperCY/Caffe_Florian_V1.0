-- Selecciona la base existente en Workbench antes de ejecutar el archivo.
-- Detén la aplicación mientras actualizas el esquema.
SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
          AND table_name = 'detalle_pedido' AND column_name = 'stock_descontado'),
  'SELECT 1',
  'ALTER TABLE detalle_pedido ADD COLUMN stock_descontado INT NULL');
PREPARE migracion_stock FROM @ddl;
EXECUTE migracion_stock;
DEALLOCATE PREPARE migracion_stock;

CREATE TABLE IF NOT EXISTS serie_comprobante (
  serie CHAR(4) PRIMARY KEY,
  ultimo_numero INT NOT NULL
) ENGINE=InnoDB;

INSERT INTO serie_comprobante (serie, ultimo_numero)
SELECT 'BF01', COALESCE(MAX(numero), 0) FROM comprobante WHERE serie = 'BF01'
ON DUPLICATE KEY UPDATE ultimo_numero = GREATEST(serie_comprobante.ultimo_numero,
    (SELECT COALESCE(MAX(numero), 0) FROM comprobante WHERE serie = 'BF01'));

CREATE TABLE IF NOT EXISTS mensaje_contacto (
  id_mensaje INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(80) NOT NULL,
  correo VARCHAR(120) NOT NULL,
  telefono VARCHAR(20) NULL,
  motivo VARCHAR(20) NOT NULL,
  fecha DATE NULL,
  hora TIME NULL,
  personas INT NULL,
  mensaje TEXT NOT NULL,
  recibido TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
          AND table_name = 'producto' AND column_name = 'version'),
  'SELECT 1',
  'ALTER TABLE producto ADD COLUMN version BIGINT NOT NULL DEFAULT 0');
PREPARE migracion_version FROM @ddl;
EXECUTE migracion_version;
DEALLOCATE PREPARE migracion_version;

CREATE TABLE IF NOT EXISTS intento_compra (
  id_usuario INT NOT NULL,
  clave CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  huella CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  id_pedido INT NULL,
  PRIMARY KEY (id_usuario, clave),
  CONSTRAINT fk_intento_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario),
  CONSTRAINT fk_intento_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido)
) ENGINE=InnoDB;
