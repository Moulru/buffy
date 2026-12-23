#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p /tmp/classes /tmp/sidekick-live
source tests/host.sh
compile Web.java Research.java Followup.java Visuals.java Evidence.java tests/Test6.java tests/Picture8.java
python -u tests/live.py "$@" | tee "/tmp/sidekick-live/$1.log"
