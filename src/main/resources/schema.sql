DROP TABLE IF EXISTS employees;
CREATE TABLE employees (
  id BIGINT PRIMARY KEY,
  tenant_id VARCHAR(40) NOT NULL,
  first_name VARCHAR(80) NOT NULL,
  last_name VARCHAR(80) NOT NULL,
  email VARCHAR(160) NOT NULL,
  job_title VARCHAR(100) NOT NULL,
  salary DECIMAL(12,2) NOT NULL,
  national_id VARCHAR(40) NOT NULL
);
