-- Permissions
INSERT INTO users.permissions (name, description)
VALUES ('MUSIC_LISTEN', 'Listen to music')
ON CONFLICT (name) DO NOTHING;

INSERT INTO users.permissions (name, description)
VALUES ('MUSIC_UPLOAD', 'Upload music')
ON CONFLICT (name) DO NOTHING;

INSERT INTO users.permissions (name, description)
VALUES ('MUSIC_MANAGE', 'Manage music')
ON CONFLICT (name) DO NOTHING;

INSERT INTO users.permissions (name, description)
VALUES ('PLAYLIST_CREATE', 'Create playlist')
ON CONFLICT (name) DO NOTHING;

INSERT INTO users.permissions (name, description)
VALUES ('PLAYLIST_MANAGE', 'Manage playlist')
ON CONFLICT (name) DO NOTHING;

INSERT INTO users.permissions (name, description)
VALUES ('USER_MANAGE', 'Manage users')
ON CONFLICT (name) DO NOTHING;

-- ROLE_USER: listen + create playlist
INSERT INTO users.role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM users.roles r
JOIN users.permissions p ON p.name IN ('MUSIC_LISTEN', 'PLAYLIST_CREATE')
WHERE r.name = 'ROLE_USER'
ON CONFLICT DO NOTHING;

-- ROLE_ADMIN: all permissions
INSERT INTO users.role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM users.roles r
JOIN users.permissions p ON p.name IN (
    'MUSIC_LISTEN',
    'MUSIC_UPLOAD',
    'MUSIC_MANAGE',
    'PLAYLIST_CREATE',
    'PLAYLIST_MANAGE',
    'USER_MANAGE'
)
WHERE r.name = 'ROLE_ADMIN'
ON CONFLICT DO NOTHING;

-- ROLE_ARTIST: listen + upload music
INSERT INTO users.roles (name, description)
VALUES ('ROLE_ARTIST', 'Artist / music uploader role')
ON CONFLICT (name) DO NOTHING;

INSERT INTO users.role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM users.roles r
JOIN users.permissions p ON p.name IN ('MUSIC_LISTEN', 'MUSIC_UPLOAD')
WHERE r.name = 'ROLE_ARTIST'
ON CONFLICT DO NOTHING;
