-- Insert default users matching Keycloak user IDs
-- These UUIDs MUST match the 'sub' claim from Keycloak JWT tokens

INSERT INTO users (id, full_name, email, organization, role, department, storage_quota, notes) VALUES
-- Legacy Users (from Lab 3 / Initial Setup)
('2da391c7-19c2-4392-80db-afee07bbf03d', 'admin user', 'adminuser@mail.com', 'Example Corp', 'ADMIN', 'IT', 107374182400, 'System administrator'),
('716a1fdd-14ce-43f9-b0a2-fe7d8c5e269f', 'manager user', 'manageruser@mail.com', 'Example Corp', 'MANAGER', 'Sales', 53687091200, 'Department manager'),
('59a3f281-8c64-4b64-9254-eb385b26ce65', 'staff user', 'staffuser@mail.com', 'Example Corp', 'STAFF', 'Sales', 10737418240, 'Regular staff member'),

-- Lab 4 Demo Users (Documented in README)
('f4b8880b-725d-40eb-98be-9b2be82f26eb', 'Admin IT', 'admin_it@example.com', 'Example Corp', 'ADMIN', 'IT', 1000000000, 'Demo Admin IT'),
('b42bce6f-7f5c-4c2f-8436-6827690ebb6e', 'Manager Sales', 'manager_sales@example.com', 'Example Corp', 'MANAGER', 'Sales', 1000000000, 'Demo Manager Sales'),
('c81eb266-0882-4c5e-95ee-60bef6853be0', 'Staff Sales', 'staff_sales@example.com', 'Example Corp', 'STAFF', 'Sales', 1000000000, 'Demo Staff Sales'),
('fc980adc-994e-43e4-8b6d-2a0c393ba099', 'Manager Finance', 'manager_finance@example.com', 'Example Corp', 'MANAGER', 'Finance', 1000000000, 'Demo Manager Finance'),
('1a8307bf-caca-4deb-bb83-a5bda7da6a52', 'Staff Finance', 'staff_finance@example.com', 'Example Corp', 'STAFF', 'Finance', 1000000000, 'Demo Staff Finance')
ON CONFLICT (id) DO NOTHING;
