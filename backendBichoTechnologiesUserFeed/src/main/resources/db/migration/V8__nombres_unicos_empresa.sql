-- Keep every existing company. Retain the original name on the earliest registration.
DO $$
DECLARE
    duplicate_row record;
    candidate text;
    suffix text;
    attempt integer;
BEGIN
    FOR duplicate_row IN
        SELECT id, nombre
        FROM (
            SELECT id, nombre, row_number() OVER (
                PARTITION BY lower(btrim(nombre)) ORDER BY created_at, id
            ) AS occurrence
            FROM empresa
        ) ranked
        WHERE occurrence > 1
    LOOP
        attempt := 0;
        LOOP
            suffix := ' (' || left(duplicate_row.id::text, 8) ||
                CASE WHEN attempt = 0 THEN '' ELSE '-' || attempt::text END || ')';
            candidate := rtrim(left(duplicate_row.nombre, 160 - length(suffix))) || suffix;
            EXIT WHEN NOT EXISTS (
                SELECT 1 FROM empresa WHERE lower(btrim(nombre)) = lower(btrim(candidate))
            );
            attempt := attempt + 1;
        END LOOP;
        UPDATE empresa SET nombre = candidate, updated_at = now(), version = version + 1
        WHERE id = duplicate_row.id;
    END LOOP;
END $$;

CREATE UNIQUE INDEX empresa_nombre_unico_idx ON empresa (lower(btrim(nombre)));
CREATE INDEX empresa_recientes_idx ON empresa (created_at DESC, id DESC);
