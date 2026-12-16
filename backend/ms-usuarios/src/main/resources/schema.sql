CREATE TABLE IF NOT EXISTS guardian_user (
    id VARCHAR(36) PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    domicilio VARCHAR(200) NOT NULL,
    telefono VARCHAR(30) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    pass_hash VARCHAR(255) NOT NULL,
    rol VARCHAR(30) NOT NULL
);

CREATE TABLE IF NOT EXISTS guardian_session (
    token_hash VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    expires BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES guardian_user(id)
);

CREATE TABLE IF NOT EXISTS guardian_reset (
    token_hash VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL UNIQUE,
    expires BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES guardian_user(id)
);

CREATE TABLE IF NOT EXISTS guardian_google (
    google_sub VARCHAR(255) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL UNIQUE,
    FOREIGN KEY (user_id) REFERENCES guardian_user(id)
);
