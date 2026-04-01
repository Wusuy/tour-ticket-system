-- Phase 2 database initialization script

CREATE DATABASE IF NOT EXISTS tour_ticket_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE tour_ticket_system;

DROP TABLE IF EXISTS ticket_verify_record;
DROP TABLE IF EXISTS ticket_order;
DROP TABLE IF EXISTS ticket;
DROP TABLE IF EXISTS scenic;
DROP TABLE IF EXISTS `user`;

CREATE TABLE `user` (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL,
  password VARCHAR(128) NOT NULL,
  phone VARCHAR(20) DEFAULT NULL,
  real_name VARCHAR(64) DEFAULT NULL,
  id_card_no VARCHAR(32) DEFAULT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE scenic (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  scenic_name VARCHAR(128) NOT NULL,
  address VARCHAR(255) NOT NULL,
  open_time VARCHAR(10) NOT NULL,
  close_time VARCHAR(10) NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ticket (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  scenic_id BIGINT NOT NULL,
  ticket_name VARCHAR(128) NOT NULL,
  ticket_type VARCHAR(32) NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  total_stock INT NOT NULL,
  available_stock INT NOT NULL,
  limit_per_user INT NOT NULL DEFAULT 1,
  sale_start_time DATETIME NOT NULL,
  sale_end_time DATETIME NOT NULL,
  visit_date DATE NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_ticket_scenic_id (scenic_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ticket_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  request_id VARCHAR(64) NOT NULL,
  order_no VARCHAR(64) NOT NULL,
  user_id BIGINT NOT NULL,
  ticket_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  total_amount DECIMAL(10,2) NOT NULL,
  status VARCHAR(32) NOT NULL,
  pay_time DATETIME DEFAULT NULL,
  cancel_time DATETIME DEFAULT NULL,
  close_time DATETIME DEFAULT NULL,
  verify_time DATETIME DEFAULT NULL,
  version INT NOT NULL DEFAULT 0,
  remark VARCHAR(255) DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_request_id (request_id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_order_status_create_time (status, create_time),
  KEY idx_order_user_id (user_id),
  KEY idx_order_ticket_id (ticket_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ticket_verify_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  order_no VARCHAR(64) NOT NULL,
  verifier_id BIGINT NOT NULL,
  verify_time DATETIME NOT NULL,
  verify_channel VARCHAR(32) NOT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_verify_order_no (order_no),
  KEY idx_verify_order_no (order_no),
  KEY idx_verify_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO `user` (username, password, phone, real_name, id_card_no, status)
VALUES ('test', '123456', '13800000000', 'Test User', '110101199001010001', 1);

INSERT INTO scenic (scenic_name, address, open_time, close_time, status)
VALUES
('West Lake Scenic Area', 'Hangzhou, Zhejiang', '08:00', '18:00', 1),
('Yellow Mountain Scenic Area', 'Huangshan, Anhui', '07:30', '17:30', 1);

INSERT INTO ticket (scenic_id, ticket_name, ticket_type, price, total_stock, available_stock, limit_per_user,
                    sale_start_time, sale_end_time, visit_date, status)
VALUES
(1, 'West Lake Adult Ticket', 'ADULT', 80.00, 1000, 1000, 2, '2026-01-01 00:00:00', '2026-12-31 23:59:59', '2026-04-01', 1),
(1, 'West Lake Child Ticket', 'CHILD', 40.00, 500, 500, 2, '2026-01-01 00:00:00', '2026-12-31 23:59:59', '2026-04-01', 1),
(2, 'Yellow Mountain Adult Ticket', 'ADULT', 190.00, 800, 800, 3, '2026-01-01 00:00:00', '2026-12-31 23:59:59', '2026-04-02', 1),
(2, 'Yellow Mountain Senior Ticket', 'SENIOR', 120.00, 300, 300, 1, '2026-01-01 00:00:00', '2026-12-31 23:59:59', '2026-04-02', 1);

