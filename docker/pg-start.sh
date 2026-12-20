#!/bin/sh
set -eu

# The administrative credential stays with this database. Only the application
# credential is shared with clients through a separate, read-only mount.
make_secret() {
    if [ ! -s "$1" ]; then
        if [ -s "$PGDATA/PG_VERSION" ]; then
            echo "Database exists but a credential is missing. Restore the paired volumes." >&2
            exit 1
        fi
        (umask 077; od -An -N32 -tx1 /dev/urandom | tr -d ' \n' > "$1.tmp")
        [ "$(wc -c < "$1.tmp")" -eq 64 ]
        mv "$1.tmp" "$1"
    fi
    chown postgres:postgres "$1"
    chmod "$2" "$1"
}

make_secret "$POSTGRES_PASSWORD_FILE" 400
make_secret /run/app-secret/password 444
exec /usr/local/bin/docker-entrypoint.sh postgres \
    -c log_statement=none -c log_min_error_statement=panic -c log_parameter_max_length_on_error=0
