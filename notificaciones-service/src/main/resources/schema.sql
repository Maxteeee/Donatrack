CREATE TABLE IF NOT EXISTS contacto (
    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    importacion_clave VARCHAR(100) NULL UNIQUE,
    importacion_huella VARCHAR(64) NULL,
    destinatario_tipo VARCHAR(32) NOT NULL,
    destinatario_id BIGINT NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    medio VARCHAR(50) NOT NULL,
    contacto VARCHAR(255) NOT NULL,
    CONSTRAINT uk_contacto_destinatario UNIQUE (destinatario_tipo, destinatario_id)
);

CREATE TABLE IF NOT EXISTS medio_contacto (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tipo VARCHAR(50) NOT NULL,
    valor VARCHAR(255) NOT NULL
    );

CREATE TABLE IF NOT EXISTS notificacion (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(36) NULL,
    destinatario_tipo VARCHAR(32) NOT NULL,
    destinatario_id BIGINT NOT NULL,
    contacto_id BIGINT NULL,
    medio_id BIGINT NULL,
    mensaje TEXT NOT NULL,
    tipo VARCHAR(40) NOT NULL,
    titulo VARCHAR(255) NOT NULL,
    fecha_emision DATETIME(6) NOT NULL,
    leida BOOLEAN NOT NULL DEFAULT FALSE,
    enviada BOOLEAN NOT NULL DEFAULT FALSE,
    INDEX idx_notificacion_destinatario_fecha (destinatario_tipo, destinatario_id, fecha_emision, id),
    CONSTRAINT uk_notificacion_event_id UNIQUE (event_id),
    CONSTRAINT fk_notificacion_contacto FOREIGN KEY (contacto_id) REFERENCES contacto(user_id),
    CONSTRAINT fk_notificacion_medio FOREIGN KEY (medio_id) REFERENCES medio_contacto(id)
    );
