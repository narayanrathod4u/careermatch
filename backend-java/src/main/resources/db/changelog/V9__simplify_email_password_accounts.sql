ALTER TABLE user_accounts ALTER COLUMN username DROP NOT NULL;
ALTER TABLE user_accounts ALTER COLUMN phone DROP NOT NULL;
DROP TABLE signup_challenges;
