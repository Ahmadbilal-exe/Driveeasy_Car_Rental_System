-- DriveEasy CRFMS Database Setup Script
-- Safe to run on MySQL 8. Does NOT drop existing tables or delete existing user/booking records.

CREATE DATABASE IF NOT EXISTS driveeasy_crfms
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Create dedicated application user (change password before production use)
-- CREATE USER IF NOT EXISTS 'driveeasy'@'localhost' IDENTIFIED BY 'CHANGE_ME_PASSWORD';
-- GRANT ALL PRIVILEGES ON driveeasy_crfms.* TO 'driveeasy'@'localhost';
-- FLUSH PRIVILEGES;

USE driveeasy_crfms;

-- Hibernate (spring.jpa.hibernate.ddl-auto=update) automatically creates/updates all 14 tables:
-- users, branches, vehicles, bookings, customer_verifications, driver_assignments,
-- rental_inspections, rental_agreements, invoices, payments, maintenance_records,
-- notifications, ratings, complaints.

-- Optional Demo Branches (inserted only if not already present)
INSERT INTO branches (branch_name, city, address, phone, active)
SELECT 'Main Branch', 'Peshawar', 'University Road, Peshawar', '091-5841000', b'1'
WHERE NOT EXISTS (SELECT 1 FROM branches WHERE branch_name = 'Main Branch' AND city = 'Peshawar');

INSERT INTO branches (branch_name, city, address, phone, active)
SELECT 'Blue Area Branch', 'Islamabad', 'Jinnah Avenue, Blue Area', '051-2801000', b'1'
WHERE NOT EXISTS (SELECT 1 FROM branches WHERE branch_name = 'Blue Area Branch' AND city = 'Islamabad');

INSERT INTO branches (branch_name, city, address, phone, active)
SELECT 'Gulberg Branch', 'Lahore', 'Main Boulevard, Gulberg III', '042-3575100', b'1'
WHERE NOT EXISTS (SELECT 1 FROM branches WHERE branch_name = 'Gulberg Branch' AND city = 'Lahore');
