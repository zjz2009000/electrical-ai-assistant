# H2 local database migration for v0.6.1-phase2.1

Stop the application before running the migration.

```sql
ALTER TABLE designs
ALTER COLUMN status SET DATA TYPE ENUM(
    'DRAFT',
    'BLOCKED',
    'READY_FOR_REVIEW',
    'IN_REVIEW',
    'APPROVED',
    'SUPERSEDED'
);
```

Database:

```text
jdbc:h2:file:${user.home}/.electrical-ai/electrical-ai
```

Reason:

The original H2 enum was created before `IN_REVIEW` was added to `DesignStatus`.
Hibernate `ddl-auto=update` does not reliably update members of an existing H2 enum column.

The migration preserves existing projects, revisions, approvals, and releases.
