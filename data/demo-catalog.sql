-- Synthetic demo catalog: invented books, authors and barcodes (NFR-10).
-- Load it with the command in README.md ("Load the demo books"). Run it once, on an empty catalog.
BEGIN;

INSERT INTO category (name) VALUES ('Computer Science'), ('History'), ('Fiction');

INSERT INTO author (name) VALUES ('Lina Haddad'), ('Omar Nasser'), ('Sara Khalil'), ('Adam Reed');

INSERT INTO title (isbn, title, publisher, publication_year, description, replacement_price, category_id)
VALUES
    ('9780000000019', 'Java for Beginners', 'Demo Press', 2022, 'First steps in Java programming.', 18.500,
        (SELECT id FROM category WHERE name = 'Computer Science')),
    ('9780000000026', 'Databases in Practice', 'Demo Press', 2021, 'Tables, keys and SQL by example.', 24.000,
        (SELECT id FROM category WHERE name = 'Computer Science')),
    ('9780000000033', 'A Short History of Libraries', 'Amman Books', 2015, NULL, 12.750,
        (SELECT id FROM category WHERE name = 'History')),
    ('9780000000040', 'The Quiet Reading Room', 'Amman Books', 2019, 'A mystery set in a university library.', 8.000,
        (SELECT id FROM category WHERE name = 'Fiction'));

INSERT INTO title_author (title_id, author_id, author_order)
SELECT t.id, a.id, link.author_order
  FROM (VALUES ('9780000000019', 'Lina Haddad', 0),
               ('9780000000019', 'Omar Nasser', 1),
               ('9780000000026', 'Omar Nasser', 0),
               ('9780000000033', 'Sara Khalil', 0),
               ('9780000000040', 'Adam Reed', 0)) AS link (isbn, author, author_order)
  JOIN title t ON t.isbn = link.isbn
  JOIN author a ON a.name = link.author;

-- "The Quiet Reading Room" has no available copy, to show "0 available" in search.
INSERT INTO book_copy (barcode, shelf_location, status, title_id)
SELECT c.barcode, c.shelf_location, c.status, t.id
  FROM (VALUES ('DEMO-0001', 'CS-01', 'AVAILABLE', '9780000000019'),
               ('DEMO-0002', 'CS-01', 'AVAILABLE', '9780000000019'),
               ('DEMO-0003', 'CS-01', 'DAMAGED', '9780000000019'),
               ('DEMO-0004', 'CS-02', 'AVAILABLE', '9780000000026'),
               ('DEMO-0005', 'HI-01', 'AVAILABLE', '9780000000033'),
               ('DEMO-0006', 'FI-01', 'LOST', '9780000000040')) AS c (barcode, shelf_location, status, isbn)
  JOIN title t ON t.isbn = c.isbn;

COMMIT;
