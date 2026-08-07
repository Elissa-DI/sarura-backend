CREATE TABLE activity (
                          id SERIAL PRIMARY KEY,
                          owner_id  VARCHAR(36) NOT NULL,
                          title VARCHAR(255) NOT NULL,
                          description TEXT NOT NULL,
                          date DATE NOT NULL,
                          status VARCHAR(255) DEFAULT 'PENDING'
);
