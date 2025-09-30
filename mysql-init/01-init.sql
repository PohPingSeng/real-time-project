-- Create database if not exists
CREATE DATABASE IF NOT EXISTS youtube_db;

-- Create user and grant permissions
CREATE USER IF NOT EXISTS 'user'@'%' IDENTIFIED BY 'password';
GRANT ALL PRIVILEGES ON youtube_db.* TO 'user'@'%';

-- Grant root access from any host
CREATE USER IF NOT EXISTS 'root'@'%' IDENTIFIED BY 'root';
GRANT ALL PRIVILEGES ON *.* TO 'root'@'%' WITH GRANT OPTION;

-- Flush privileges to apply changes
FLUSH PRIVILEGES;
