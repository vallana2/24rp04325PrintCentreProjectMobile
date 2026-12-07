-- Campus Print Centre - MySQL export (schema + the two preconfigured accounts)
-- Import with phpMyAdmin into the database created on your hosting panel.

CREATE TABLE IF NOT EXISTS users (
  user_id       INT AUTO_INCREMENT PRIMARY KEY,
  full_name     VARCHAR(100) NOT NULL,
  username      VARCHAR(50)  NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role          ENUM('staff_requester','print_operator') NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS print_requests (
  request_id     INT AUTO_INCREMENT PRIMARY KEY,
  requester_id   INT NOT NULL,
  document_title VARCHAR(255) NOT NULL,
  page_count     INT NOT NULL,
  copies         INT NOT NULL,
  print_mode     ENUM('black_and_white','colour') NOT NULL,
  file_path      VARCHAR(255) NOT NULL,
  status         ENUM('pending','in_progress','ready') NOT NULL DEFAULT 'pending',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted_at     DATETIME NULL DEFAULT NULL,
  CONSTRAINT fk_print_requester FOREIGN KEY (requester_id)
    REFERENCES users(user_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Exactly two preconfigured accounts (passwords are bcrypt hashes)
INSERT INTO users (full_name, username, password_hash, role) VALUES
('Staff Requester', 'requester1', '$2y$10$/7nu3ZaEdaeLwmCK/oH//u.k1keE.ujVr8grQqe1R5NMGXppst.xS', 'staff_requester'),
('Print Operator',  'operator1',  '$2y$10$K..jw/xcK5zRFRSUBynjOeYxLzXF/tv0KguFOqUi4XMSj.R6LeqDS', 'print_operator');
