-- Rebrand company and seeded accounts to TSN Enterprises Pvt Ltd

UPDATE app_users
SET company_name = 'TSN Enterprises Pvt Ltd',
    email = 'admin@tsnenterprises.com',
    avatar = 'https://i.pravatar.cc/150?u=tsnadmin'
WHERE user_code = 'admin';

UPDATE app_users
SET company_name = 'TSN Enterprises Pvt Ltd',
    email = 'operator@tsnenterprises.com',
    avatar = 'https://i.pravatar.cc/150?u=tsnoperator'
WHERE user_code = 'operator';

UPDATE app_users
SET company_name = 'TSN Enterprises Pvt Ltd'
WHERE company_name = 'WGL Global Marine Pvt Ltd';
