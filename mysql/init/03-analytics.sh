#!/bin/bash
# Base de datos de analytics-service: los data marts (proyecciones del data lake).
# Se ejecuta una sola vez, con el volumen de MySQL vacío, después de 01 y 02.
# En una base ya creada se puede lanzar a mano:
#   docker compose exec mysql-db bash /docker-entrypoint-initdb.d/03-analytics.sh
set -e

mysql --user=root --password="$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS analytics;
USE analytics;

-- Eventos del lago ya aplicados a los marts: así ninguno se cuenta dos veces.
CREATE TABLE IF NOT EXISTS processed_events (
    event_id CHAR(36) PRIMARY KEY
);

-- Mart 1: una fila por partida.
CREATE TABLE IF NOT EXISTS games_history (
    game_id     CHAR(36)     PRIMARY KEY,
    white_id    CHAR(36)     NULL,
    black_id    CHAR(36)     NULL,
    status      VARCHAR(20)  NOT NULL,
    moves_count INT          NOT NULL,
    result      VARCHAR(20)  NULL,
    reason      VARCHAR(20)  NULL,
    created_at  TIMESTAMP(6) NOT NULL,
    finished_at TIMESTAMP(6) NULL,
    INDEX (white_id),
    INDEX (black_id)
);

-- Mart 2: una fila por jugador.
CREATE TABLE IF NOT EXISTS player_stats (
    player_id CHAR(36) PRIMARY KEY,
    played    INT      NOT NULL,
    wins      INT      NOT NULL,
    losses    INT      NOT NULL,
    draws     INT      NOT NULL
);

-- Usuario de analytics-service: todo en su base y, de la de autenticación,
-- solo leer el id y el nombre de los usuarios (nunca credentials ni sessions).
CREATE USER IF NOT EXISTS 'analytics'@'%' IDENTIFIED BY '${ANALYTICS_DB_PASSWORD}';
GRANT SELECT, INSERT, UPDATE, DELETE ON analytics.* TO 'analytics'@'%';
GRANT SELECT (id, username) ON ${MYSQL_DATABASE}.users TO 'analytics'@'%';
SQL
