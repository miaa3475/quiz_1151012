CREATE TABLE IF NOT EXISTS quiz_settings (
 quiz_id BIGINT PRIMARY KEY, theme VARCHAR(7) NOT NULL DEFAULT '#566d5e', deleted_at DATETIME,
 FOREIGN KEY (quiz_id) REFERENCES quiz(id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS quiz_jump (
 option_id BIGINT PRIMARY KEY, target_no INT NOT NULL,
 FOREIGN KEY (option_id) REFERENCES question_option(id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS quiz_favorite (
 user_account VARCHAR(50) NOT NULL, quiz_id BIGINT NOT NULL,
 PRIMARY KEY(user_account,quiz_id),
 FOREIGN KEY (user_account) REFERENCES quiz_user(account) ON DELETE CASCADE,
 FOREIGN KEY (quiz_id) REFERENCES quiz(id) ON DELETE CASCADE
);
