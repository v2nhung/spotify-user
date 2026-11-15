CREATE SCHEMA IF NOT EXISTS users;

CREATE TABLE IF NOT EXISTS users.users (
   id BIGSERIAL PRIMARY KEY,
   keycloak_id VARCHAR(36) UNIQUE NOT NULL,
   username VARCHAR(50) UNIQUE NOT NULL,
   email VARCHAR(100) UNIQUE NOT NULL,
   full_name VARCHAR(100),
   avatar_url VARCHAR(255),
   created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
   updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
   created_by VARCHAR(100),
   updated_by VARCHAR(100),
   is_deleted BOOLEAN DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS users.roles (
   id BIGSERIAL PRIMARY KEY,
   name VARCHAR(50) UNIQUE NOT NULL,
   description VARCHAR(255),
   created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
   updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
   created_by VARCHAR(100),
   updated_by VARCHAR(100),
   is_deleted BOOLEAN DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS users.permissions (
   id BIGSERIAL PRIMARY KEY,
   name VARCHAR(100) UNIQUE NOT NULL,
   description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS users.user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users.users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES users.roles(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS users.role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permissions_role FOREIGN KEY (role_id) REFERENCES users.roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_role_permissions_perm FOREIGN KEY (permission_id) REFERENCES users.permissions(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_users_keycloak_id ON users.users(keycloak_id);
CREATE INDEX IF NOT EXISTS idx_users_email ON users.users(email);

INSERT INTO users.roles (name, description)
VALUES ('ROLE_USER', 'Default user role')
ON CONFLICT (name) DO NOTHING;

INSERT INTO users.roles (name, description)
VALUES ('ROLE_ADMIN', 'Administrator role')
ON CONFLICT (name) DO NOTHING;
