CREATE DATABASE IF NOT EXISTS smartcampus;
USE smartcampus;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'STUDENT') NOT NULL DEFAULT 'STUDENT',
    department VARCHAR(120) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email)
);

CREATE TABLE IF NOT EXISTS events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(180) NOT NULL,
    description TEXT NOT NULL,
    event_date DATE NOT NULL,
    event_time TIME NOT NULL,
    venue VARCHAR(180) NOT NULL,
    department VARCHAR(120) NOT NULL,
    category VARCHAR(80) NOT NULL DEFAULT 'Workshop',
    mode VARCHAR(20) NOT NULL DEFAULT 'Offline',
    max_participants INT NOT NULL,
    image_url VARCHAR(600) NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS registrations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_registrations_user_event (user_id, event_id),
    KEY idx_registrations_user_id (user_id),
    KEY idx_registrations_event_id (event_id),
    CONSTRAINT fk_registrations_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_registrations_event
        FOREIGN KEY (event_id) REFERENCES events (id)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS interaction_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    interaction_type VARCHAR(24) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_interaction_user (user_id),
    KEY idx_interaction_event (event_id),
    KEY idx_interaction_type_created (interaction_type, created_at),
    CONSTRAINT fk_interaction_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_interaction_event
        FOREIGN KEY (event_id) REFERENCES events (id)
        ON DELETE CASCADE
);
