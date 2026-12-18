#!/usr/bin/env bash
# Dijalankan dari akar repo SETELAH zip diekstrak: menghapus berkas lama dan memberi izin eksekusi skrip.
set -eu
[ -f DELETED.txt ] && xargs -a DELETED.txt rm -f
chmod +x scripts/*.sh scripts/*.py 2>/dev/null || true
echo "Selesai. Berkas pembantu (APPLY.sh, DELETED.txt, README-DELTA.txt) boleh dihapus."
