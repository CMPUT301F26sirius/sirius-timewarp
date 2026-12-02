#!/bin/bash
# Start Firebase emulators and export changes to the saved seed data on exit.
# Usage: ./scripts/edit-seed.sh

set -euo pipefail

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROJECT_ID="timewarp-a1a7b"
SEED_DATA_DIR="${REPO_ROOT}/firebase-seed-data"
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

echo -e "${BLUE}Starting Firebase emulators in edit mode...${NC}"
echo "Project ID: $PROJECT_ID"
echo "Data location: $SEED_DATA_DIR"
echo ""
echo -e "${YELLOW}Changes will be saved on exit (Ctrl+C)${NC}"
echo ""

# Start emulators with import and export
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

firebase emulators:start \
    --config firebase.emulator.json \
    --project "$PROJECT_ID" \
    --import="$SEED_DATA_DIR" \
    --export-on-exit="$SEED_DATA_DIR"

echo ""
echo -e "${GREEN}✓ Emulators stopped. Data exported to $SEED_DATA_DIR${NC}"
