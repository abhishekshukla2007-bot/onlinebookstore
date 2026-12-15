INSERT INTO books
(isbn, title, author, price, created_at, updated_at)
VALUES
('9780132350884', 'Clean Code',
 'Robert C. Martin', 599.00,
 CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

('9780134685991', 'Effective Java',
 'Joshua Bloch', 799.00,
 CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

('9780201633610', 'Design Patterns',
 'Erich Gamma et al.', 899.00,
 CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

('9780134494166', 'Clean Architecture',
 'Robert C. Martin', 699.00,
 CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

('9780201616224', 'The Pragmatic Programmer',
 'Andrew Hunt and David Thomas', 749.00,
 CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);