-- PostgreSQL does not index foreign keys by itself. Search counts the available copies of every title it
-- finds, so without this index each count reads the whole book_copy table (NFR-02).
CREATE INDEX ix_book_copy_title_id ON book_copy (title_id);
