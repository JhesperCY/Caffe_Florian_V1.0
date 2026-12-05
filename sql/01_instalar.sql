-- Instalación inicial para una base nueva. Para una base existente, usa 02_actualizar.sql.

CREATE DATABASE IF NOT EXISTS caffe_florian CHARACTER SET utf8mb4;
USE caffe_florian;

CREATE TABLE rol (
  id_rol INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(30) NOT NULL,
  PRIMARY KEY (id_rol),
  UNIQUE KEY uk_rol_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE usuario (
  id_usuario INT NOT NULL AUTO_INCREMENT,
  id_rol INT NOT NULL,
  nombres VARCHAR(80) NOT NULL,
  apellidos VARCHAR(80) NOT NULL,
  email VARCHAR(120) NOT NULL,
  password VARCHAR(100) NOT NULL COMMENT 'hash BCrypt, nunca texto plano',
  dni CHAR(8) NULL,
  telefono VARCHAR(15) NULL,
  activo TINYINT(1) NOT NULL DEFAULT 1,
  fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_usuario),
  UNIQUE KEY uk_usuario_email (email),
  CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol (id_rol)
) ENGINE=InnoDB;

CREATE TABLE categoria (
  id_categoria INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(60) NOT NULL,
  slug VARCHAR(40) NOT NULL COMMENT 'el mismo valor que usa el filtro del catalogo (data-categoria)',
  descripcion VARCHAR(200) NULL,
  activo TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (id_categoria),
  UNIQUE KEY uk_categoria_nombre (nombre),
  UNIQUE KEY uk_categoria_slug (slug)
) ENGINE=InnoDB;

CREATE TABLE proveedor (
  id_proveedor INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(100) NOT NULL,
  ubicacion VARCHAR(100) NULL,
  descripcion VARCHAR(255) NULL,
  telefono VARCHAR(15) NULL,
  email VARCHAR(120) NULL,
  activo TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (id_proveedor)
) ENGINE=InnoDB;

CREATE TABLE producto (
  id_producto INT NOT NULL AUTO_INCREMENT,
  version BIGINT NOT NULL DEFAULT 0,
  id_categoria INT NOT NULL,
  id_proveedor INT NULL,
  nombre VARCHAR(120) NOT NULL,
  descripcion VARCHAR(255) NOT NULL,
  detalle TEXT NULL COMMENT 'texto largo del modal de descripcion',
  precio DECIMAL(10,2) NOT NULL,
  precio_oferta DECIMAL(10,2) NULL COMMENT 'si no es NULL, el producto esta en oferta',
  stock INT NOT NULL DEFAULT 0,
  controla_stock TINYINT(1) NOT NULL DEFAULT 1 COMMENT '0 para catering y suscripciones',
  tipo VARCHAR(10) NOT NULL DEFAULT 'VENTA' COMMENT 'VENTA o RESERVA',
  config_modal VARCHAR(40) NULL COMMENT 'id del modal configurable (catering)',
  imagen VARCHAR(150) NULL,
  activo TINYINT(1) NOT NULL DEFAULT 1,
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_producto),
  KEY idx_producto_categoria (id_categoria),
  CONSTRAINT fk_producto_categoria FOREIGN KEY (id_categoria) REFERENCES categoria (id_categoria),
  CONSTRAINT fk_producto_proveedor FOREIGN KEY (id_proveedor) REFERENCES proveedor (id_proveedor),
  CONSTRAINT ck_producto_precio CHECK (precio >= 0),
  CONSTRAINT ck_producto_oferta CHECK (precio_oferta IS NULL OR (precio_oferta >= 0 AND precio_oferta < precio)),
  CONSTRAINT ck_producto_stock CHECK (stock >= 0),
  CONSTRAINT ck_producto_tipo CHECK (tipo IN ('VENTA', 'RESERVA'))
) ENGINE=InnoDB;

CREATE TABLE estado_pedido (
  id_estado INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(30) NOT NULL,
  descripcion VARCHAR(120) NULL,
  orden INT NOT NULL,
  PRIMARY KEY (id_estado),
  UNIQUE KEY uk_estado_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE metodo_pago (
  id_metodo INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(30) NOT NULL,
  PRIMARY KEY (id_metodo),
  UNIQUE KEY uk_metodo_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE pedido (
  id_pedido INT NOT NULL AUTO_INCREMENT,
  id_usuario INT NOT NULL,
  id_estado INT NOT NULL,
  fecha_pedido DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  direccion_entrega VARCHAR(200) NOT NULL,
  op_gravada DECIMAL(10,2) NOT NULL COMMENT 'total / 1.18',
  igv DECIMAL(10,2) NOT NULL COMMENT 'total - op_gravada',
  total DECIMAL(10,2) NOT NULL,
  observaciones VARCHAR(255) NULL,
  PRIMARY KEY (id_pedido),
  KEY idx_pedido_usuario (id_usuario),
  KEY idx_pedido_estado (id_estado),
  KEY idx_pedido_fecha (fecha_pedido),
  CONSTRAINT fk_pedido_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario),
  CONSTRAINT fk_pedido_estado FOREIGN KEY (id_estado) REFERENCES estado_pedido (id_estado),
  CONSTRAINT ck_pedido_total CHECK (total >= 0)
) ENGINE=InnoDB;

CREATE TABLE detalle_pedido (
  id_detalle INT NOT NULL AUTO_INCREMENT,
  id_pedido INT NOT NULL,
  id_producto INT NOT NULL,
  nombre_producto VARCHAR(150) NOT NULL COMMENT 'copia del nombre al momento de la compra',
  personalizacion VARCHAR(500) NULL COMMENT 'seleccion de catering (postres, cafes, preparacion, restricciones)',
  precio_unitario DECIMAL(10,2) NOT NULL,
  cantidad INT NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL,
  stock_descontado INT NULL,
  PRIMARY KEY (id_detalle),
  KEY idx_detalle_pedido (id_pedido),
  KEY idx_detalle_producto (id_producto),
  CONSTRAINT fk_detalle_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido) ON DELETE CASCADE,
  CONSTRAINT fk_detalle_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto),
  CONSTRAINT ck_detalle_cantidad CHECK (cantidad > 0)
) ENGINE=InnoDB;

CREATE TABLE pago (
  id_pago INT NOT NULL AUTO_INCREMENT,
  id_pedido INT NOT NULL,
  id_metodo INT NOT NULL,
  monto DECIMAL(10,2) NOT NULL,
  fecha_pago DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  referencia VARCHAR(30) NULL COMMENT 'ultimos 4 digitos de la tarjeta o codigo de operacion Yape; nunca el numero completo',
  PRIMARY KEY (id_pago),
  KEY idx_pago_pedido (id_pedido),
  CONSTRAINT fk_pago_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido),
  CONSTRAINT fk_pago_metodo FOREIGN KEY (id_metodo) REFERENCES metodo_pago (id_metodo),
  CONSTRAINT ck_pago_monto CHECK (monto > 0)
) ENGINE=InnoDB;

CREATE TABLE comprobante (
  id_comprobante INT NOT NULL AUTO_INCREMENT,
  id_pedido INT NOT NULL,
  serie CHAR(4) NOT NULL DEFAULT 'BF01',
  numero INT NOT NULL,
  fecha_emision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_comprobante),
  UNIQUE KEY uk_comprobante_pedido (id_pedido),
  UNIQUE KEY uk_comprobante_serie_numero (serie, numero),
  CONSTRAINT fk_comprobante_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido)
) ENGINE=InnoDB;

CREATE TABLE historial_estado_pedido (
  id_historial INT NOT NULL AUTO_INCREMENT,
  id_pedido INT NOT NULL,
  id_estado INT NOT NULL,
  id_usuario INT NULL COMMENT 'quien hizo el cambio (admin o el propio cliente)',
  fecha_cambio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  comentario VARCHAR(200) NULL,
  PRIMARY KEY (id_historial),
  KEY idx_historial_pedido (id_pedido),
  CONSTRAINT fk_historial_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido) ON DELETE CASCADE,
  CONSTRAINT fk_historial_estado FOREIGN KEY (id_estado) REFERENCES estado_pedido (id_estado),
  CONSTRAINT fk_historial_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
) ENGINE=InnoDB;

-- ===== datos iniciales =====

INSERT INTO rol (nombre) VALUES ('ADMIN'), ('CLIENTE');

INSERT INTO categoria (nombre, slug) VALUES
  ('Cafe en Grano y Molido', 'cafe-grano'),
  ('Maquinas y Accesorios', 'maquinas'),
  ('Souvenirs y Merchandising', 'souvenirs'),
  ('Postres al por Mayor', 'postres-mayor'),
  ('Kits de Regalo', 'kits-regalo'),
  ('Capsulas de Cafe', 'capsulas'),
  ('Suscripcion Mensual', 'suscripcion'),
  ('Catering', 'catering');

INSERT INTO estado_pedido (nombre, descripcion, orden) VALUES
  ('PENDIENTE', 'Pedido creado, esperando el pago', 1),
  ('PAGADO', 'Pago confirmado, comprobante emitido', 2),
  ('EN_PREPARACION', 'Se esta preparando el pedido', 3),
  ('ENVIADO', 'El pedido salio a reparto', 4),
  ('ENTREGADO', 'El cliente recibio el pedido', 5),
  ('CANCELADO', 'Pedido cancelado', 6);

INSERT INTO metodo_pago (nombre) VALUES ('YAPE'), ('TARJETA');

INSERT INTO proveedor (nombre, ubicacion, descripcion) VALUES
  ('Finca El Paraiso', 'Quindio, Colombia', 'Cafe arabica cultivado entre 1500 y 1800 metros de altitud, cosechado a mano.'),
  ('Molinos Andinos', 'Lima, Peru', 'Harinas y materia prima para la reposteria artesanal.'),
  ('Lacteos del Valle', 'Cajamarca, Peru', 'Leche fresca y productos lacteos para las bebidas a base de cafe.');

INSERT INTO producto (id_categoria, id_proveedor, nombre, descripcion, detalle, precio, precio_oferta, stock, controla_stock, tipo, config_modal, imagen) VALUES
  ((SELECT id_categoria FROM categoria WHERE slug = 'cafe-grano'), 1, 'Cafe Colombiano Supremo 500g', 'Molido, tueste medio, notas a chocolate y frutos secos.', 'Grano seleccionado del Eje Cafetero colombiano, molido para metodos de filtrado. Conoce lo que hace especial a esta bolsa:\nfa-mountain-sun|Origen|Cultivado en el Eje Cafetero colombiano, entre 1500 y 1800 metros de altitud.\nfa-fire|Tueste|Tueste medio, resalta notas a chocolate y frutos secos, con acidez balanceada.\nfa-leaf|Empaque Eco-friendly|Bolsa compostable con valvula de desgasificacion, mantiene el cafe fresco por mas tiempo.\nTIP: Ideal para prepararlo en metodos de filtrado como V60 o Chemex.', 45.00, NULL, 50, 1, 'VENTA', NULL, 'cafe-colombiano-500g.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'cafe-grano'), 1, 'Cafe en Grano Tueste Oscuro 1kg', 'Ideal para espresso, cuerpo intenso y final prolongado.', 'Grano entero pensado para quienes preparan su propio espresso en casa. Conoce lo que hace especial a esta bolsa:\nfa-mountain-sun|Origen|Mezcla de granos de Brasil y Peru, seleccionados por su cuerpo.\nfa-fire|Tueste|Tueste oscuro, sabor intenso y amargor controlado, ideal para espresso.\nfa-leaf|Empaque Eco-friendly|Bolsa con cierre hermetico reutilizable, formato familiar de 1kg.\nTIP: Perfecto para cafeteras de espresso y moledores domesticos.', 78.00, NULL, 50, 1, 'VENTA', NULL, 'cafe-tueste-oscuro-1kg.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'cafe-grano'), 1, 'Cafe Descafeinado Molido 250g', 'Mismo sabor, sin cafeina. Ideal para las noches.', 'Mismo sabor de siempre, para disfrutar a cualquier hora. Conoce lo que hace especial a esta bolsa:\nfa-mountain-sun|Origen|Grano colombiano sometido a un proceso de descafeinado natural por agua.\nfa-fire|Tueste|Tueste medio, conserva el sabor completo del cafe sin la cafeina.\nfa-leaf|Empaque Eco-friendly|Bolsa compostable de 250g, ideal para consumo diario sin desperdicio.\nTIP: Contiene menos del 0.1% de cafeina, apto para cualquier hora del dia.', 32.00, NULL, 50, 1, 'VENTA', NULL, 'cafe-descafeinado-250g.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'maquinas'), NULL, 'Cafetera Espresso Manual', 'Para quienes quieren preparar espresso real en casa.', 'Para quienes quieren preparar un espresso de verdad en casa, con control total del proceso.\nfa-bolt|Potencia y Presion|15 bares de presion, motor de 1350W, calentamiento rapido.\nfa-layer-group|Material|Acero inoxidable con base de aluminio fundido, resistente y duradero.\nfa-box-open|Incluye|Portafiltro, vaporizador de leche y 2 tazas espresso de regalo.\nTIP: Incluye garantia de 12 meses por defectos de fabricacion.', 450.00, NULL, 50, 1, 'VENTA', NULL, 'cafetera-espresso-manual.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'maquinas'), NULL, 'Prensa Francesa 600ml', 'Metodo de filtrado clasico, resalta el cuerpo del cafe.', 'Metodo de filtrado clasico que resalta el cuerpo y los aceites naturales del cafe.\nfa-ruler|Capacidad|600ml, rinde aproximadamente 4 tazas.\nfa-layer-group|Material|Vidrio borosilicato resistente al calor con estructura de acero inoxidable.\nfa-box-open|Incluye|Filtro de malla fina reemplazable y tapa con bisagra.\nTIP: Ideal para granos de tueste medio a oscuro.', 89.00, NULL, 50, 1, 'VENTA', NULL, 'prensa-francesa.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'maquinas'), NULL, 'Moledor de Cafe Manual', 'Muelas de ceramica, ajuste de molienda en 6 niveles.', 'Compacto y portatil, perfecto para moler tu cafe justo antes de prepararlo.\nfa-layer-group|Material|Muelas cronicas de ceramica, cuerpo de acero inoxidable.\nfa-ruler|Capacidad|30 gramos de grano por carga, 6 niveles de ajuste de molienda.\nfa-box-open|Incluye|Bolsa de transporte, ideal para llevar de viaje.\nTIP: Compatible con cualquier metodo de preparacion, desde espresso hasta filtrado.', 65.00, NULL, 50, 1, 'VENTA', NULL, 'moledor-manual.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'souvenirs'), NULL, 'Taza Caffe Florian Edicion Venecia', 'Ceramica, 350ml, diseño inspirado en la cafeteria original.', 'Pieza de coleccion inspirada en la historica cafeteria de Venecia que da nombre a nuestra marca.\nfa-layer-group|Material|Ceramica de alta resistencia, acabado brillante.\nfa-ruler|Capacidad|350ml, tamaño estandar para cafe con leche.\nfa-hand-sparkles|Cuidados|Apta para microondas y lavavajillas.\nTIP: ¡20% de descuento por tiempo limitado!', 35.00, 28.00, 50, 1, 'VENTA', NULL, 'taza-edicion-venecia.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'souvenirs'), NULL, 'Llavero de Grano de Cafe', 'Resina transparente con grano de cafe real en su interior.', 'Pieza unica hecha a mano, un pequeño recuerdo de Caffe Florian para llevar a todos lados.\nfa-layer-group|Material|Resina transparente con un grano de cafe real en su interior.\nfa-ruler|Tamaño|Aproximadamente 4cm, incluye argolla metalica.\nfa-hand-sparkles|Cuidados|Evitar exposicion prolongada al sol para que no se decolore.\nTIP: Hecho a mano, cada pieza es ligeramente distinta.', 15.00, NULL, 50, 1, 'VENTA', NULL, 'llavero-grano-cafe.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'souvenirs'), NULL, 'Polera Caffe Florian', '100% algodon, disponible en tallas S a XL.', 'Lleva el espiritu de Caffe Florian a donde vayas con esta polera de corte clasico.\nfa-layer-group|Material|100% algodon peinado, logo bordado en el pecho.\nfa-ruler|Tallas|Disponible de S a XL, corte unisex.\nfa-hand-sparkles|Cuidados|Lavar a maquina con agua fria, no usar secadora.\nTIP: Indicar talla deseada al momento de finalizar la compra.', 55.00, NULL, 50, 1, 'VENTA', NULL, 'polera-caffe-florian.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'postres-mayor'), 2, 'Caja de 12 Alfajores de Cafe', 'Ideal para compartir en la oficina o reuniones.', 'Alfajores hechos el mismo dia, perfectos para compartir en la oficina o en reuniones.\nfa-box|Presentacion|Caja de 12 unidades individuales envueltas.\nfa-seedling|Ingredientes|Manjar blanco artesanal con cobertura de cafe.\nfa-temperature-low|Conservacion|Consumir dentro de 5 dias, mantener en lugar fresco y seco.\nTIP: Hecho el mismo dia de tu pedido para garantizar frescura.', 60.00, NULL, 50, 1, 'VENTA', NULL, 'caja-alfajores-12.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'postres-mayor'), 2, 'Docena de Brownies', 'Brownies de chocolate con nueces, para 12 personas.', '12 unidades de brownie de chocolate, horneados artesanalmente.\nfa-box|Presentacion|12 unidades individuales, ideal para 12 personas.\nfa-seedling|Ingredientes|Chocolate semi-amargo y nueces.\nfa-temperature-low|Conservacion|Refrigerar si no se consume el mismo dia.\nTIP: ¡17% de descuento esta semana!', 72.00, 60.00, 50, 1, 'VENTA', NULL, 'docena-brownies.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'postres-mayor'), 2, 'Caja de 50 Mini Cheesecakes', 'Perfecto para eventos grandes y reuniones corporativas.', 'Presentacion individual pensada para eventos grandes y reuniones corporativas.\nfa-box|Presentacion|50 unidades individuales, ideal para eventos grandes.\nfa-seedling|Ingredientes|Base de galleta y queso crema artesanal.\nfa-temperature-low|Conservacion|Requiere refrigeracion, pedir con 48 horas de anticipacion.\nTIP: Recomendado pedir con anticipacion para eventos.', 250.00, NULL, 50, 1, 'RESERVA', NULL, 'caja-mini-cheesecakes-50.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'kits-regalo'), NULL, 'Kit Cafe + Taza + Chocolate', 'El regalo perfecto para cualquier ocasion.', 'El regalo perfecto para cualquier ocasion, listo para entregar.\nfa-gift|Contenido|Bolsa de cafe 250g, taza Caffe Florian y chocolate artesanal.\nfa-box|Presentacion|Caja de regalo con cinta decorativa, lista para entregar.\nfa-heart|Ideal para|Cumpleaños, dia del padre o la madre, agradecimientos.\nTIP: Disponible para envio directo con tarjeta de dedicatoria.', 85.00, NULL, 50, 1, 'VENTA', NULL, 'kit-cafe-taza-chocolate.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'kits-regalo'), NULL, 'Kit Degustacion 3 Origenes', 'Tres bolsas de 100g de cafes de distintas regiones.', 'Compara perfiles de sabor de distintos origenes en un solo kit.\nfa-gift|Contenido|3 bolsas de 100g: Colombia, Peru y Brasil.\nfa-box|Presentacion|Caja con tarjetas descriptivas de cada origen.\nfa-heart|Ideal para|Amantes del cafe que quieren comparar sabores.\nTIP: Un recorrido por 3 regiones cafeteras distintas.', 120.00, NULL, 50, 1, 'VENTA', NULL, 'kit-degustacion-3-origenes.jpg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'kits-regalo'), NULL, 'Caja Regalo Premium Florian', 'Nuestra seleccion mas completa para regalar.', 'Nuestra seleccion mas completa, pensada para dejar una gran impresion.\nfa-gift|Contenido|Cafe en grano 500g, prensa francesa chica, taza, alfajores y llavero.\nfa-box|Presentacion|Caja de madera reutilizable.\nfa-heart|Ideal para|Regalos corporativos o fechas especiales.\nTIP: La caja de madera puede reutilizarse como organizador.', 150.00, NULL, 50, 1, 'VENTA', NULL, 'caja-regalo-premium.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'capsulas'), NULL, 'Capsulas Espresso Clasico x10', 'Compatibles con cafeteras de capsula estandar.', 'Rapidez y sabor en cada capsula, pensadas para el dia a dia.\nfa-plug|Compatibilidad|Cafeteras de capsula estandar.\nfa-gauge-high|Intensidad|Media-alta (7/10), sabor clasico de espresso.\nfa-box|Presentacion|Caja de 10 capsulas de aluminio reciclable.\nTIP: Aluminio 100% reciclable, cuida el planeta mientras disfrutas tu cafe.', 38.00, NULL, 50, 1, 'VENTA', NULL, 'capsulas-espresso-clasico.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'capsulas'), NULL, 'Capsulas Vainilla x10', 'Cafe con notas dulces de vainilla natural.', 'Un toque dulce y aromatico para variar tu rutina de cafe.\nfa-plug|Compatibilidad|Cafeteras de capsula estandar.\nfa-gauge-high|Intensidad|Suave (4/10), con notas dulces de vainilla natural.\nfa-box|Presentacion|Caja de 10 capsulas de aluminio reciclable.\nTIP: Recomendado acompañar con leche vaporizada.', 40.00, NULL, 50, 1, 'VENTA', NULL, 'capsulas-vainilla.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'capsulas'), NULL, 'Capsulas Descafeinado x10', 'Para disfrutar el cafe a cualquier hora del dia.', 'El mismo ritual del cafe, sin cafeina, para cualquier momento del dia.\nfa-plug|Compatibilidad|Cafeteras de capsula estandar.\nfa-gauge-high|Intensidad|Media (5/10).\nfa-box|Presentacion|Caja de 10 capsulas, descafeinado por proceso natural de agua.\nTIP: Contiene menos del 0.1% de cafeina.', 38.00, NULL, 50, 1, 'VENTA', NULL, 'capsulas-descafeinado.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'suscripcion'), NULL, 'Plan Basico', '1 bolsa de 250g de cafe cada mes, en tu puerta.', 'La forma mas simple de nunca quedarte sin cafe en casa.\nfa-calendar-days|Frecuencia|1 bolsa de 250g cada mes, entregada en tu domicilio.\nfa-star|Beneficios|Cafe recien tostado directo a tu puerta cada mes.\nfa-rotate|Flexibilidad|Cancela cuando quieras, sin permanencia minima.\nTIP: Envio incluido dentro de Lima Metropolitana.', 35.00, NULL, 0, 0, 'VENTA', NULL, 'plan-basico-suscripcion.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'suscripcion'), NULL, 'Plan Explorador', '2 bolsas al mes, origen rotativo cada entrega.', 'Para quienes quieren descubrir un origen nuevo cada mes.\nfa-calendar-days|Frecuencia|2 bolsas de 250g cada mes, origen rotativo.\nfa-star|Beneficios|Descubre nuevos origenes y perfiles de sabor cada entrega.\nfa-rotate|Flexibilidad|Cancela cuando quieras, sin permanencia minima.\nTIP: Envio incluido dentro de Lima Metropolitana.', 65.00, NULL, 0, 0, 'VENTA', NULL, 'plan-explorador-suscripcion.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'suscripcion'), NULL, 'Plan Premium', '3 bolsas al mes mas un producto de merchandising sorpresa.', 'La experiencia completa de Caffe Florian, mes a mes.\nfa-calendar-days|Frecuencia|3 bolsas de 250g cada mes.\nfa-star|Beneficios|Incluye un articulo sorpresa de merchandising cada mes.\nfa-rotate|Flexibilidad|Cancela cuando quieras, sin permanencia minima.\nTIP: Envio incluido dentro de Lima Metropolitana.', 110.00, NULL, 0, 0, 'VENTA', NULL, 'plan-premium-suscripcion.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'catering'), NULL, 'Catering para Recepciones', 'Bodas, aniversarios y celebraciones especiales. Minimo 20 personas.', NULL, 10.00, NULL, 0, 0, 'RESERVA', 'modalCateringRecepciones', 'catering-recepciones.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'catering'), NULL, 'Catering Corporativo / Reuniones', 'Para reuniones de empresa y capacitaciones. Minimo 15 personas.', NULL, 8.00, NULL, 0, 0, 'RESERVA', 'modalCateringCorporativo', 'catering-corporativo.svg'),
  ((SELECT id_categoria FROM categoria WHERE slug = 'catering'), NULL, 'Catering para Exposiciones e Inauguraciones', 'Ferias, exposiciones e inauguraciones. Minimo 30 personas.', NULL, 9.00, NULL, 0, 0, 'RESERVA', 'modalCateringExposiciones', 'catering-exposiciones.svg');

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

CREATE TABLE IF NOT EXISTS intento_compra (
  id_usuario INT NOT NULL,
  clave CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  huella CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  id_pedido INT NULL,
  PRIMARY KEY (id_usuario, clave),
  CONSTRAINT fk_intento_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario),
  CONSTRAINT fk_intento_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido)
) ENGINE=InnoDB;
