ALTER TABLE books
ADD COLUMN available_stock INT NOT NULL DEFAULT 0;

ALTER TABLE books
ADD CONSTRAINT chk_books_available_stock
CHECK (available_stock >= 0);