CREATE DATABASE IF NOT EXISTS studentcertificate;
USE studentcertificate;

CREATE TABLE IF NOT EXISTS admin (
    emailid VARCHAR(255) NOT NULL PRIMARY KEY,
    pwd VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS student (
    usn VARCHAR(64) NOT NULL PRIMARY KEY,
    name VARCHAR(255),
    mobile VARCHAR(32),
    emailid VARCHAR(255),
    pwd VARCHAR(255),
    fpath VARCHAR(512),
    generated_hash VARCHAR(128),
    registration_date DATETIME,
    branch VARCHAR(128)
);

-- Seed an initial admin row in the admin table (emailid, pwd).
-- On application startup, AppStartupRunner hashes any non-BCrypt value in admin and student tables.
