-- One-time migration for existing survey installations with a registered mod account.
ALTER TABLE quiz_user ADD COLUMN role VARCHAR(10) NOT NULL DEFAULT 'USER';
UPDATE quiz_user SET role='ADMIN' WHERE account='mod';
ALTER TABLE quiz ADD COLUMN creator_account VARCHAR(50) NULL;
UPDATE quiz SET creator_account='mod' WHERE creator_account IS NULL;
ALTER TABLE quiz MODIFY creator_account VARCHAR(50) NOT NULL,
 ADD CONSTRAINT fk_quiz_creator FOREIGN KEY (creator_account) REFERENCES quiz_user(account);
