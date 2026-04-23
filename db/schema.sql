CREATE DATABASE zklogin;

USE zklogin;

CREATE TABLE users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) UNIQUE,
  password_hash TEXT,
  salt TEXT
);

CREATE TABLE nonce (
  username VARCHAR(50),
  nonce TEXT,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);