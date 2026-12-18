#!/usr/bin/env bash
# Dijalankan dari akar repo SETELAH zip diekstrak.
set -eu
[ -f DELETED.txt ] && xargs -a DELETED.txt rm -f
rm -f DELETED.txt README-DELTA.txt APPLY.sh
echo "Selesai: berkas lama dihapus dan berkas pembantu dibersihkan."
