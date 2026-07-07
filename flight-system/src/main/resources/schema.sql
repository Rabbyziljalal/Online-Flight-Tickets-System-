-- Add missing aircraft_type column to flights table
ALTER TABLE flights ADD COLUMN IF NOT EXISTS aircraft_type VARCHAR(50) NULL AFTER total_seats;