CREATE TABLE IF NOT EXISTS guardian_event (
    id VARCHAR(36) PRIMARY KEY,
    titulo VARCHAR(150) NOT NULL,
    descripcion VARCHAR(2000) NOT NULL,
    ubicacion VARCHAR(250) NOT NULL,
    prioridad VARCHAR(20) NOT NULL,
    estado VARCHAR(20) NOT NULL,
    fecha_hora VARCHAR(50) NOT NULL,
    motivo_cierre VARCHAR(40),
    camera_id VARCHAR(36),
    reportado_por_id VARCHAR(36) NOT NULL,
    reportado_por_nombre VARCHAR(200) NOT NULL
);
