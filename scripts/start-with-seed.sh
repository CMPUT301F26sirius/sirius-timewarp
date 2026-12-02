#!/bin/bash
# Start Firebase emulators with the saved seed data; changes are not exported.
# Usage: ./scripts/start-with-seed.sh

set -euo pipefail

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROJECT_ID="timewarp-a1a7b"
SEED_DATA_DIR="${REPO_ROOT}/firebase-seed-data"
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

echo -e "${BLUE}Starting Firebase emulators with saved seed data...${NC}"
echo "Project ID: $PROJECT_ID"
echo "Seed data: $SEED_DATA_DIR"
echo ""

# Check if seed data exists
if [ ! -d "$SEED_DATA_DIR" ] || [ -z "$(ls -A "$SEED_DATA_DIR" 2>/dev/null)" ]; then
    echo -e "${RED}Warning: No seed data found in $SEED_DATA_DIR${NC}"
    echo "Starting with empty emulator. Use ./scripts/edit-seed.sh to populate data."
    echo ""
    export JAVA_HOME
    export PATH="$JAVA_HOME/bin:$PATH"
    firebase emulators:start \
        --config firebase.emulator.json \
        --project "$PROJECT_ID" \
        --import="$SEED_DATA_DIR"
else
    echo -e "${GREEN}Seed data found. Starting with imported data...${NC}"
    echo ""
    export JAVA_HOME
    export PATH="$JAVA_HOME/bin:$PATH"
    firebase emulators:start \
        --config firebase.emulator.json \
        --project "$PROJECT_ID" \
        --import="$SEED_DATA_DIR"
fi

echo -e "${GREEN}✓ Firebase emulators running${NC}"
echo "UI: http://localhost:4000"
echo ""
echo "Press Ctrl+C to stop. Changes made this session will not be exported."
