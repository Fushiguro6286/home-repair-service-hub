-- One-time local database setup for Home Repair Service Hub (Lab 02).
-- Run as a PostgreSQL superuser:
--   psql -U postgres -f db/setup.sql
-- Choose your own password and put the same value in local.properties (never commit it).

CREATE ROLE home_repair LOGIN PASSWORD 'choose-a-password';
CREATE DATABASE home_repair_service_hub OWNER home_repair;

-- Tables are created by Hibernate on first start (spring.jpa.hibernate.ddl-auto=update):
--   customer_profiles, customer_profile_tags, repair_requests, repair_request_tags
