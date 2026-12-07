-- Seed default roles required by authentication.
-- Safe/idempotent: inserts only missing role names.

INSERT INTO roles (role_name)
SELECT v.role_name
FROM (
    SELECT 'ADMIN' AS role_name
    UNION ALL SELECT 'TEACHER'
    UNION ALL SELECT 'STUDENT'
    UNION ALL SELECT 'PARENT'
) v
WHERE NOT EXISTS (SELECT 1 FROM roles r WHERE r.role_name = v.role_name);
