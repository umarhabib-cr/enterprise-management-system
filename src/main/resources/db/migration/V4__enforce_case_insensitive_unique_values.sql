CREATE UNIQUE INDEX uq_users_email_lower ON users (LOWER(email));
CREATE UNIQUE INDEX uq_employees_email_lower ON employees (LOWER(email));
CREATE UNIQUE INDEX uq_departments_name_lower ON departments (LOWER(name));
