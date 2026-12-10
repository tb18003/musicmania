#!/usr/bin/env bash
#
# MusicMania - open-source Spotify listening statistics.
# Copyright (C) 2026 MusicMania contributors
# SPDX-License-Identifier: GPL-3.0-or-later
#
# Applies the pending migrations in database/supabase/migrations to the hosted Supabase project,
# the same steps as docs/setup/cloud-deploy.md ("New migration"), with a preview first.
#
# Usage (Git Bash, macOS/Linux or Google Cloud Shell; needs Node for npx):
#   database/scripts/push-migrations.sh [project-ref]
#
# - The project ref is only needed the first time (Project Settings -> General), or set
#   SUPABASE_PROJECT_REF. After that the folder stays linked (database/supabase/.temp, git-ignored).
# - The database password and the access token are never passed as arguments: the Supabase CLI
#   asks for them, so they do not end up in the shell history.
# - Nothing is applied without your confirmation: the CLI shows the migrations and asks first.

set -euo pipefail

SUPABASE_CLI="supabase@3.1.0"
DATABASE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
supabase() { npx --yes "$SUPABASE_CLI" "$@"; }

cd "$DATABASE_DIR"

if [[ ! -s supabase/.temp/project-ref ]]; then
    ref="${1:-${SUPABASE_PROJECT_REF:-}}"
    if [[ -z "$ref" ]]; then
        echo "This folder is not linked to a Supabase project yet." >&2
        echo "Run: $0 <project-ref>   (Project Settings -> General in the Supabase dashboard)" >&2
        exit 1
    fi
    echo "==> Linking to project $ref (log in with an access token from https://supabase.com/dashboard/account/tokens if asked)"
    supabase login
    supabase link --project-ref "$ref"
fi

echo "==> Local migrations vs. the hosted migration history"
supabase migration list --remote

echo
echo "==> Migrations that would be applied (dry run, nothing changes)"
supabase db push --remote --dry-run

echo
echo "==> Applying them (the CLI asks for confirmation)"
supabase db push --remote

echo
echo "Done. The hosted schema is up to date; the API picks the changes up on its next request."
