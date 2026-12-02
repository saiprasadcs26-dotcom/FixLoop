-- FixLoop schema, version 1. Never edit this file after it has run; add V2__..., V3__... instead.

CREATE TABLE users (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  name        VARCHAR(100) NOT NULL,
  email       VARCHAR(100) NOT NULL,
  password    VARCHAR(255) NOT NULL,
  role        VARCHAR(20)  NOT NULL,
  blocked     TINYINT(1)   NOT NULL DEFAULT 0,
  created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT uq_users_email UNIQUE (email),
  CONSTRAINT chk_users_role CHECK (role IN ('CUSTOMER','TECHNICIAN','ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE technicians (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  user_id       BIGINT       NOT NULL,
  skills        VARCHAR(255),
  rating        DOUBLE       NOT NULL DEFAULT 0,
  rating_count  INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uq_technicians_user UNIQUE (user_id),
  CONSTRAINT fk_technicians_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE products (
  id                        BIGINT         NOT NULL AUTO_INCREMENT,
  user_id                   BIGINT         NOT NULL,
  name                      VARCHAR(100)   NOT NULL,
  category                  VARCHAR(50),
  price                     DECIMAL(12,2),
  purchase_date             DATE,
  warranty_end_date         DATE,
  expected_lifespan_months  INT,
  invoice_path              VARCHAR(255),
  PRIMARY KEY (id),
  CONSTRAINT fk_products_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE INDEX idx_products_user ON products (user_id);
CREATE INDEX idx_products_warranty_end ON products (warranty_end_date);

CREATE TABLE repair_requests (
  id              BIGINT         NOT NULL AUTO_INCREMENT,
  product_id      BIGINT         NOT NULL,
  technician_id   BIGINT,
  issue           TEXT           NOT NULL,
  status          VARCHAR(20)    NOT NULL,
  estimated_cost  DECIMAL(12,2),
  final_cost      DECIMAL(12,2),
  created_at      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  completed_at    DATETIME(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_repairs_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE,
  CONSTRAINT fk_repairs_technician FOREIGN KEY (technician_id) REFERENCES users (id),
  CONSTRAINT chk_repairs_status CHECK (status IN
    ('REQUESTED','ASSIGNED','ESTIMATE_SENT','APPROVED','IN_PROGRESS','COMPLETED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE INDEX idx_repairs_product ON repair_requests (product_id);
CREATE INDEX idx_repairs_technician ON repair_requests (technician_id);
CREATE INDEX idx_repairs_status ON repair_requests (status);

CREATE TABLE feedback (
  id         BIGINT NOT NULL AUTO_INCREMENT,
  repair_id  BIGINT NOT NULL,
  rating     INT    NOT NULL,
  comment    TEXT,
  PRIMARY KEY (id),
  CONSTRAINT uq_feedback_repair UNIQUE (repair_id),
  CONSTRAINT fk_feedback_repair FOREIGN KEY (repair_id) REFERENCES repair_requests (id) ON DELETE CASCADE,
  CONSTRAINT chk_feedback_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE notifications (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  user_id     BIGINT       NOT NULL,
  message     VARCHAR(255) NOT NULL,
  read_flag   TINYINT(1)   NOT NULL DEFAULT 0,
  sent_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  dedupe_key  VARCHAR(100),
  PRIMARY KEY (id),
  CONSTRAINT uq_notifications_dedupe UNIQUE (dedupe_key),
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE INDEX idx_notifications_user ON notifications (user_id);
