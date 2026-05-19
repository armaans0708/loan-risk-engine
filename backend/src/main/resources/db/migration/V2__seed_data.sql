-- Flyway Migration V2: Seed Data
-- Passwords are BCrypt hashes of: Admin@123, Manager@123, Officer@123

INSERT INTO users (id, username, password_hash, full_name, email, role, branch_code, is_active)
VALUES
  ('a0000001-0000-0000-0000-000000000001', 'admin',
   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
   'System Admin', 'admin@loanengine.com', 'ADMIN', 'HQ001', true),
  ('a0000001-0000-0000-0000-000000000002', 'manager1',
   '$2a$10$GkBqVSmWkFKvGiIVBKnOaO1wRlEjhkbFk.iqAqM7EzLdqbA.NTtTu',
   'Priya Sharma', 'priya.sharma@loanengine.com', 'MANAGER', 'DEL001', true),
  ('a0000001-0000-0000-0000-000000000003', 'officer1',
   '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uDyj1S/GS',
   'Rahul Verma', 'rahul.verma@loanengine.com', 'LOAN_OFFICER', 'DEL001', true);

-- Sample Applicants
INSERT INTO applicants (id, full_name, date_of_birth, pan_number, email, phone,
  address_line1, city, state, pincode, employment_type, employer_name, monthly_income, years_employed)
VALUES
  ('b0000001-0000-0000-0000-000000000001', 'Amit Kumar', '1988-05-15', 'ABCPK1234A',
   'amit.kumar@email.com', '9876543210', '12 MG Road', 'Delhi', 'Delhi', '110001',
   'SALARIED', 'Infosys Ltd', 85000, 5.5),
  ('b0000001-0000-0000-0000-000000000002', 'Sunita Patel', '1992-08-22', 'BCDPL5678B',
   'sunita.patel@email.com', '9876543211', '45 Park Street', 'Mumbai', 'Maharashtra', '400001',
   'SALARIED', 'HDFC Bank', 120000, 7.0),
  ('b0000001-0000-0000-0000-000000000003', 'Rajesh Singh', '1979-12-03', 'CDEQS9012C',
   'rajesh.singh@email.com', '9876543212', '78 Anna Nagar', 'Chennai', 'Tamil Nadu', '600040',
   'SELF_EMPLOYED', NULL, 200000, 12.0),
  ('b0000001-0000-0000-0000-000000000004', 'Deepa Nair', '1995-03-18', 'DEFRT3456D',
   'deepa.nair@email.com', '9876543213', '23 Indiranagar', 'Bangalore', 'Karnataka', '560038',
   'SALARIED', 'Wipro Technologies', 65000, 2.5),
  ('b0000001-0000-0000-0000-000000000005', 'Vikram Mehta', '1985-11-30', 'EFGVU7890E',
   'vikram.mehta@email.com', '9876543214', '56 Banjara Hills', 'Hyderabad', 'Telangana', '500034',
   'BUSINESS', 'Mehta Exports', 350000, 8.0);

-- Credit Profiles
INSERT INTO credit_profiles (applicant_id, credit_score, bureau_name, report_date,
  total_accounts, active_accounts, delinquent_accounts, total_outstanding_debt,
  credit_utilization_pct, dpd_30, dpd_60, dpd_90, enquiries_6months)
VALUES
  ('b0000001-0000-0000-0000-000000000001', 742, 'CIBIL', CURRENT_DATE, 6, 3, 0, 450000, 28.5, 0, 0, 0, 1),
  ('b0000001-0000-0000-0000-000000000002', 810, 'CIBIL', CURRENT_DATE, 8, 4, 0, 200000, 15.0, 0, 0, 0, 0),
  ('b0000001-0000-0000-0000-000000000003', 685, 'CIBIL', CURRENT_DATE, 10, 6, 1, 1200000, 45.0, 1, 0, 0, 2),
  ('b0000001-0000-0000-0000-000000000004', 620, 'CIBIL', CURRENT_DATE, 3, 2, 0, 180000, 62.0, 0, 0, 0, 3),
  ('b0000001-0000-0000-0000-000000000005', 778, 'CIBIL', CURRENT_DATE, 12, 5, 0, 800000, 32.0, 0, 0, 0, 1);

-- Existing Liabilities
INSERT INTO existing_liabilities (applicant_id, liability_type, lender_name, outstanding_amount, monthly_emi, remaining_tenure_months)
VALUES
  ('b0000001-0000-0000-0000-000000000001', 'CAR_LOAN', 'SBI', 350000, 8500, 48),
  ('b0000001-0000-0000-0000-000000000002', 'HOME_LOAN', 'HDFC Bank', 2500000, 22000, 180),
  ('b0000001-0000-0000-0000-000000000003', 'PERSONAL_LOAN', 'ICICI Bank', 500000, 15000, 36),
  ('b0000001-0000-0000-0000-000000000003', 'CREDIT_CARD', 'Axis Bank', 120000, 6000, NULL),
  ('b0000001-0000-0000-0000-000000000005', 'HOME_LOAN', 'SBI', 3500000, 35000, 240);

-- Sample Loan Applications
INSERT INTO loan_applications (id, application_number, applicant_id, loan_type,
  requested_amount, requested_tenure_months, purpose, status, assigned_officer_id, submitted_at)
VALUES
  ('c0000001-0000-0000-0000-000000000001', 'LA-20240115-00001',
   'b0000001-0000-0000-0000-000000000001', 'PERSONAL', 500000, 36,
   'Home renovation', 'APPROVED', 'a0000001-0000-0000-0000-000000000003', NOW() - INTERVAL '10 days'),
  ('c0000001-0000-0000-0000-000000000002', 'LA-20240116-00002',
   'b0000001-0000-0000-0000-000000000002', 'HOME', 5000000, 240,
   'Purchase of 2BHK flat', 'UNDER_REVIEW', 'a0000001-0000-0000-0000-000000000003', NOW() - INTERVAL '5 days'),
  ('c0000001-0000-0000-0000-000000000003', 'LA-20240117-00003',
   'b0000001-0000-0000-0000-000000000003', 'BUSINESS', 2000000, 60,
   'Business expansion', 'SUBMITTED', 'a0000001-0000-0000-0000-000000000003', NOW() - INTERVAL '2 days'),
  ('c0000001-0000-0000-0000-000000000004', 'LA-20240118-00004',
   'b0000001-0000-0000-0000-000000000004', 'PERSONAL', 300000, 24,
   'Medical expenses', 'REJECTED', 'a0000001-0000-0000-0000-000000000003', NOW() - INTERVAL '7 days'),
  ('c0000001-0000-0000-0000-000000000005', 'LA-20240119-00005',
   'b0000001-0000-0000-0000-000000000005', 'AUTO', 800000, 60,
   'Purchase of SUV', 'UNDER_REVIEW', 'a0000001-0000-0000-0000-000000000003', NOW() - INTERVAL '1 day');
