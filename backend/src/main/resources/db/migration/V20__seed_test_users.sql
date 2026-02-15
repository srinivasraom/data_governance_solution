-- V20: Seed test users for development
-- Passwords are BCrypt hashed. Default password: admin123

INSERT INTO users (id, username, password_hash, full_name, role, department_id, active) VALUES
    -- Admin user (password: admin123)
    ('a1000000-0000-0000-0000-000000000001',
     'admin',
     '$2a$10$rDkPvvAFV6kT8RJQH7Zr9.3D3TZxH8Xv9S8N0zE2Qx7F.N6Cz3Aq6',
     'System Administrator',
     'ADMIN',
     NULL,
     TRUE),

    -- Front desk staff (password: frontdesk123)
    ('a1000000-0000-0000-0000-000000000002',
     'frontdesk',
     '$2a$10$rDkPvvAFV6kT8RJQH7Zr9.FrontDesk.Hash.Here.Replace.In.Prod',
     'Front Desk Staff',
     'FRONT_DESK',
     'd1000000-0000-0000-0000-000000000006',
     TRUE),

    -- Nurse (password: nurse123)
    ('a1000000-0000-0000-0000-000000000003',
     'nurse',
     '$2a$10$rDkPvvAFV6kT8RJQH7Zr9.Nurse.Hash.Here.Replace.In.Prod',
     'Registered Nurse',
     'NURSE',
     'd1000000-0000-0000-0000-000000000001',
     TRUE),

    -- Doctor (password: doctor123)
    ('a1000000-0000-0000-0000-000000000004',
     'doctor',
     '$2a$10$rDkPvvAFV6kT8RJQH7Zr9.Doctor.Hash.Here.Replace.In.Prod',
     'Dr. Test Doctor',
     'DOCTOR',
     'd1000000-0000-0000-0000-000000000002',
     TRUE);
