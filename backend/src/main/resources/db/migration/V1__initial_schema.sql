CREATE TABLE app_user (
  id CHAR(36) PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  email VARCHAR(190) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  role VARCHAR(20) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_app_user_role CHECK (role IN ('PARTICIPANT','ORGANIZER'))
);
CREATE TABLE event (
  id CHAR(36) PRIMARY KEY,
  organizer_id CHAR(36) NOT NULL,
  name VARCHAR(160) NOT NULL,
  starts_at TIMESTAMP NOT NULL,
  venue VARCHAR(200) NOT NULL,
  capacity INT NOT NULL,
  price_cents BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'draft',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_event_organizer FOREIGN KEY (organizer_id) REFERENCES app_user(id),
  CONSTRAINT chk_event_capacity CHECK (capacity >= 1),
  CONSTRAINT chk_event_price CHECK (price_cents > 0),
  CONSTRAINT chk_event_status CHECK (status IN ('draft','published','cancelled'))
);
CREATE TABLE ticket (
  id CHAR(36) PRIMARY KEY,
  event_id CHAR(36) NOT NULL,
  participant_id CHAR(36) NULL,
  buyer_email VARCHAR(190) NOT NULL,
  code VARCHAR(64) NOT NULL UNIQUE,
  status VARCHAR(20) NOT NULL,
  price_cents BIGINT NOT NULL,
  checked_in BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_ticket_event FOREIGN KEY (event_id) REFERENCES event(id),
  CONSTRAINT fk_ticket_participant FOREIGN KEY (participant_id) REFERENCES app_user(id),
  CONSTRAINT chk_ticket_status CHECK (status IN ('pending','confirmed','declined','cancelled','refunded')),
  INDEX idx_ticket_event_status (event_id,status)
);
CREATE TABLE partner_api_key (
  id CHAR(36) PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  key_hash VARCHAR(100) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
