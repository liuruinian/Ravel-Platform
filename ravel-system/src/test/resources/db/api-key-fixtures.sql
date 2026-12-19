-- Fixtures for API-Key persistence tests. Secrets are ciphertext-shaped test values only.
INSERT INTO ravel_openapi_source (source_code, display_name, document_url, service_name, allowed_host)
VALUES ('demo-openapi', 'Demo API', 'https://api.example.com/openapi.json', 'demo-service', 'api.example.com')
ON CONFLICT (source_code) DO NOTHING;
