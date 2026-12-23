#!/usr/bin/env bash
# Root-aware RAM & Snapdragon 8 Gen 2 (SM8550-AC) helper for Samsung Galaxy Z Flip 5
# Target: 8GB RAM + One UI 7 (Android 15) + OnigiriDex Cover Screen
#
# Usage:
#   bash zflip5_tune.sh --status              # Read-only diagnostics (safe, no root needed)
#   bash zflip5_tune.sh --prep-ram            # Safely drop page caches via su before loading GGUF
#   bash zflip5_tune.sh --run /path/model.gguf [coding|roleplay|cover]

set -euo pipefail

# Snapdragon 8 Gen 2 CPU topology:
#   cores 0-2: 3x Cortex-A510 (efficiency)
#   cores 3-4: 2x Cortex-A710 (performance)
#   cores 5-6: 2x Cortex-A715 (performance)
#   core  7  : 1x Cortex-X3   (prime)
# Mask 0xf8 = binary 11111000 = cores 3,4,5,6,7 (skip A510 efficiency cores for faster matmul)
PERF_CORE_MASK="0xf8"
DEFAULT_THREADS=4
HOST="127.0.0.1"
PORT="8080"

has_root() {
    if [[ "$(id -u)" == "0" ]]; then
        return 0
    fi
    command -v su >/dev/null 2>&1 || return 1
    if command -v timeout >/dev/null 2>&1; then
        timeout 2 su -c "id -u" </dev/null 2>/dev/null | grep -qx "0"
    else
        su -c "id -u" </dev/null 2>/dev/null | grep -qx "0"
    fi
}

show_status() {
    echo "=== Galaxy Z Flip 5 Runtime Diagnostics ==="
    if [[ -r /proc/meminfo ]]; then
        awk '
            /MemTotal:/     { total=$2/1024 }
            /MemAvailable:/ { avail=$2/1024 }
            /SwapTotal:/    { stot=$2/1024 }
            /SwapFree:/     { sfree=$2/1024 }
            END {
                printf "RAM Available : %.0f MB / %.0f MB\n", avail, total
                printf "ZRAM/Swap Used: %.0f MB / %.0f MB\n", (stot - sfree), stot
                if (avail < 1800) {
                    print "Status        : TIGHT — use QinAi-1.7B Q4_K_M + -c 2048 (close heavy apps first)"
                } else {
                    print "Status        : GOOD  — safe for QinAi-1.7B Q4_K_M or Q5_K_M at -c 4096"
                }
            }
        ' /proc/meminfo
    fi

    if [[ -r /proc/sys/vm/swappiness ]]; then
        echo "Swappiness    : $(cat /proc/sys/vm/swappiness)"
    fi
    if [[ -r /sys/block/zram0/disksize ]]; then
        zbytes=$(cat /sys/block/zram0/disksize)
        echo "ZRAM Size     : $((zbytes / 1024 / 1024)) MB"
    fi
    if has_root; then
        echo "Root Access   : AVAILABLE (su)"
    else
        echo "Root Access   : not detected (running in standard user mode)"
    fi
}

prep_ram() {
    if ! has_root; then
        echo "Root (su) not available — skipping cache drop. Close unused apps in Recents instead." >&2
        return 0
    fi
    echo "Syncing filesystems and dropping clean kernel page caches (safe for One UI 7)..."
    su -c "sync && echo 3 > /proc/sys/vm/drop_caches"
    show_status
}

run_server() {
    local model_path="$1"
    local mode="${2:-coding}"

    if [[ ! -f "$model_path" ]]; then
        echo "Error: GGUF model not found at: $model_path" >&2
        exit 1
    fi

    local llama_bin
    llama_bin="$(command -v llama-server || true)"
    if [[ -z "$llama_bin" ]]; then
        echo "Error: 'llama-server' not found on PATH." >&2
        echo "Install llama.cpp in Termux first (see README.md)." >&2
        exit 1
    fi

    local ctx_size=4096
    local temp=0.6
    local top_p=0.95
    local top_k=20
    local repeat_penalty=1.05

    case "$mode" in
        coding)
            ctx_size=4096
            temp=0.6
            top_p=0.95
            top_k=20
            ;;
        roleplay)
            ctx_size=4096
            temp=0.85
            top_p=0.92
            top_k=40
            repeat_penalty=1.10
            ;;
        cover)
            # Ultra-light profile for 3.4-inch OnigiriDex cover screen sessions
            ctx_size=2048
            temp=0.7
            top_p=0.85
            top_k=20
            ;;
        *)
            echo "Unknown mode '$mode'. Use: coding | roleplay | cover" >&2
            exit 1
            ;;
    esac

    echo "Starting QinAi llama-server | mode=$mode | ctx=$ctx_size | threads=$DEFAULT_THREADS"
    echo "One UI 7 RAM guard: --mmap ON, --mlock OFF, KV cache Q8_0, Flash Attention ON"
    echo "Local WebUI / OpenAI API: http://${HOST}:${PORT}"

    # Build command (pin to SD 8 Gen 2 big/prime cores when taskset is installed)
    local cmd=(
        "$llama_bin"
        -m "$model_path"
        --host "$HOST"
        --port "$PORT"
        -t "$DEFAULT_THREADS"
        -tb "$DEFAULT_THREADS"
        -c "$ctx_size"
        -b 256
        -ub 128
        -ctk q8_0
        -ctv q8_0
        -fa on
        --temp "$temp"
        --top-p "$top_p"
        --top-k "$top_k"
        --repeat-penalty "$repeat_penalty"
        --no-webui-mcp
    )

    if command -v taskset >/dev/null 2>&1; then
        echo "Pinning threads to Snapdragon 8 Gen 2 performance cores (mask $PERF_CORE_MASK)..."
        taskset "$PERF_CORE_MASK" "${cmd[@]}" &
    else
        "${cmd[@]}" &
    fi

    local pid=$!

    # If rooted, apply a gentle oom_score_adj (+100): protects llama-server from being
    # evicted like an idle cached app, while NEVER outranking One UI 7 / SystemUI (-900..-800).
    if has_root; then
        sleep 1
        if kill -0 "$pid" 2>/dev/null; then
            su -c "echo 100 > /proc/${pid}/oom_score_adj" 2>/dev/null || true
            echo "Applied safe root oom_score_adj=100 to PID $pid (One UI 7 remains protected)."
        fi
    fi

    wait "$pid"
}

case "${1:---status}" in
    --status)
        show_status
        ;;
    --prep-ram)
        prep_ram
        ;;
    --run)
        if [[ $# -lt 2 ]]; then
            echo "Usage: $0 --run /path/to/QinAi-1.7B-Q4_K_M.gguf [coding|roleplay|cover]" >&2
            exit 1
        fi
        run_server "$2" "${3:-coding}"
        ;;
    *)
        echo "Usage:"
        echo "  $0 --status"
        echo "  $0 --prep-ram"
        echo "  $0 --run /path/to/model.gguf [coding|roleplay|cover]"
        exit 1
        ;;
esac
