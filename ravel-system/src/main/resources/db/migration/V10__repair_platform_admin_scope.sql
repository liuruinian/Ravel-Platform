-- Keep the platform administrator in the platform tenant so the gateway can
-- safely honor an explicit target tenant header for cross-tenant reads.
DELETE FROM ravel_user_role ur
USING ravel_user u, ravel_role r
WHERE ur.tenant_id = 'demo'
  AND ur.user_id = u.id
  AND ur.role_id = r.id
  AND u.tenant_id = 'demo'
  AND u.username = 'admin'
  AND r.tenant_id = 'demo'
  AND r.code = 'PLATFORM_ADMIN';

INSERT INTO ravel_user_role (tenant_id, user_id, role_id)
SELECT 'demo', u.id, r.id
FROM ravel_user u
         JOIN ravel_role r ON r.tenant_id = 'demo' AND r.code = 'TENANT_ADMIN'
WHERE u.tenant_id = 'demo'
  AND u.username = 'admin'
ON CONFLICT DO NOTHING;
