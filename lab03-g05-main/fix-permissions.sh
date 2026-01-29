#!/bin/bash
set -e

# Wait for PostgreSQL to be ready
until psql -U postgres -c '\q' 2>/dev/null; do
  >&2 echo "PostgreSQL is unavailable - sleeping"
  sleep 1
done

# Fix permissions for userdb
psql -U postgres -d userdb <<-EOSQL
  GRANT ALL ON SCHEMA public TO userdb_user;
  ALTER SCHEMA public OWNER TO userdb_user;
  GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO userdb_user;
  GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO userdb_user;
  ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO userdb_user;
  ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON SEQUENCES TO userdb_user;
EOSQL

# Fix permissions for filedb
psql -U postgres -d filedb <<-EOSQL
  GRANT ALL ON SCHEMA public TO filedb_user;
  ALTER SCHEMA public OWNER TO filedb_user;
  GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO filedb_user;
  GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO filedb_user;
  ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO filedb_user;
  ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON SEQUENCES TO filedb_user;
EOSQL

echo "Permissions fixed successfully"


