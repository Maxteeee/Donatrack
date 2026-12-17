#!/bin/sh
set -eu

nginx_pid=""
ct_pid=""

cleanup() {
    if [ -n "$ct_pid" ]; then
        kill -TERM "$ct_pid" 2>/dev/null || true
    fi
    if [ -n "$nginx_pid" ]; then
        kill -TERM "$nginx_pid" 2>/dev/null || true
    fi
    wait || true
}

trap cleanup TERM INT

/docker-entrypoint.sh nginx -g 'daemon off;' &
nginx_pid=$!

for _ in $(seq 1 60); do
    if [ -f /var/run/nginx.pid ]; then
        break
    fi
    sleep 1
done

consul-template -config=/etc/consul-template/config.hcl &
ct_pid=$!

wait "$nginx_pid"
