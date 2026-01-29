-- Initialize separate databases for each microservice
-- This script runs when the PostgreSQL container is first created

-- Create users first
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_user WHERE usename = 'filedb_user') THEN
        CREATE USER filedb_user WITH PASSWORD 'filedb_pass';
    END IF;
    IF NOT EXISTS (SELECT FROM pg_user WHERE usename = 'userdb_user') THEN
        CREATE USER userdb_user WITH PASSWORD 'userdb_pass';
    END IF;
    IF NOT EXISTS (SELECT FROM pg_user WHERE usename = 'keycloak') THEN
        CREATE USER keycloak WITH PASSWORD 'keycloak';
    END IF;
END
$$;

-- Create database for FileService with owner
SELECT 'CREATE DATABASE filedb OWNER filedb_user'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'filedb')\gexec

-- Create database for UserDetailService with owner
SELECT 'CREATE DATABASE userdb OWNER userdb_user'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'userdb')\gexec

-- Create database for Keycloak with owner
SELECT 'CREATE DATABASE keycloak OWNER keycloak'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'keycloak')\gexec

-- Grant database privileges
GRANT ALL PRIVILEGES ON DATABASE filedb TO filedb_user;
GRANT ALL PRIVILEGES ON DATABASE userdb TO userdb_user;
GRANT ALL PRIVILEGES ON DATABASE keycloak TO keycloak;

