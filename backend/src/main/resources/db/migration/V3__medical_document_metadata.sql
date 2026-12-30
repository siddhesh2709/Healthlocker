ALTER TABLE medical_records
    ADD COLUMN file_name VARCHAR(255),
    ADD COLUMN content_type VARCHAR(100),
    ADD COLUMN file_size BIGINT,
    ADD COLUMN description VARCHAR(2000);
