#!/bin/bash
# wait-for-it.sh - Wait for a service to be available

set -e

TIMEOUT=30
HOST=""
PORT=""
QUIET=0

usage() {
    echo "Usage: $0 host:port [-t timeout] [-q]"
    echo ""
    echo "  -t TIMEOUT   Timeout in seconds (default: 30)"
    echo "  -q           Quiet mode"
    exit 1
}

# Parse arguments
while [[ $# -gt 0 ]]; do
    case $1 in
        *:*)
            HOST=$(echo "$1" | cut -d: -f1)
            PORT=$(echo "$1" | cut -d: -f2)
            shift
            ;;
        -t)
            TIMEOUT="$2"
            shift 2
            ;;
        -q)
            QUIET=1
            shift
            ;;
        *)
            usage
            ;;
    esac
done

if [ -z "$HOST" ] || [ -z "$PORT" ]; then
    usage
fi

if [ $QUIET -eq 0 ]; then
    echo "Waiting for $HOST:$PORT..."
fi

start_ts=$(date +%s)
while :; do
    if nc -z "$HOST" "$PORT" >/dev/null 2>&1; then
        end_ts=$(date +%s)
        if [ $QUIET -eq 0 ]; then
            echo "$HOST:$PORT is available after $((end_ts - start_ts)) seconds"
        fi
        exit 0
    fi

    sleep 1

    current_ts=$(date +%s)
    if [ $((current_ts - start_ts)) -ge $TIMEOUT ]; then
        echo "Timeout: $HOST:$PORT did not become available within $TIMEOUT seconds"
        exit 1
    fi
done
