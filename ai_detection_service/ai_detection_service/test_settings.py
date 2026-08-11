# Test-only settings override. NOT used in production/docker-compose - only
# via `manage.py test --settings=ai_detection_service.test_settings`.
#
# The real settings.py points DATABASES at a Postgres server (defaults to
# localhost:5432, disease_detection db) which is meant to run inside the
# docker-compose stack. We must not touch that live stack or its DB while
# running tests, so this override swaps in an isolated in-memory SQLite
# database instead - manage.py test's own test-database setup then creates
# a throwaway DB entirely in memory, with zero dependency on Postgres being
# reachable and zero risk to any live data.
from .settings import *  # noqa: F401,F403

DATABASES = {
    "default": {
        "ENGINE": "django.db.backends.sqlite3",
        "NAME": ":memory:",
    }
}
