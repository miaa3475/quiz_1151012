CREATE TABLE IF NOT EXISTS quiz_submission_profile (
  submission_id BIGINT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  phone VARCHAR(50) NOT NULL,
  email VARCHAR(100) NOT NULL,
  age VARCHAR(3),
  FOREIGN KEY (submission_id) REFERENCES quiz_submission(id) ON DELETE CASCADE
);
