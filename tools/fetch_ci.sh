#!/bin/bash
# Fetches the newest client-run results into out-ci/ (screenshots, logs, SUMMARY.txt).
set -e; cd "$(dirname "$0")/.."; git fetch -q --depth=1 -f origin ci-output:refs/ci/output
rm -rf out-ci; mkdir out-ci; git archive refs/ci/output | tar -x -C out-ci; git log -1 --format='%s (%cr)' refs/ci/output; ls out-ci out-ci/*/ | head -200; cat out-ci/SUMMARY.txt
