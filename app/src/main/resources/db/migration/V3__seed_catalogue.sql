-- V3: deterministic catalogue seed (Task 16).
--
-- Every test layer (integration, contract, API E2E, Playwright) relies on these
-- rows, so they are designed around edge cases, not picked at random. Tests
-- never modify them (see support/TestDataBuilders in app/src/test). Rows are
-- inserted in a fixed order, so on a fresh database the ids are 1..66 in the
-- order below. CatalogueSeedDataTest fails if any guarantee listed here is lost.
--
-- Guarantees the later tasks build on:
-- * Size: 66 records = 3 full pages plus a partial 4th at the default page size
--   of 20 (Task 17); "Jazz" alone has 23 rows, more than one page (Task 19).
-- * Accents and n with tilde for unaccent search (Task 20): Camarón de la Isla,
--   Juan Peña "El Lebrijano", Niña Pastori, Paco de Lucía, The Köln Concert,
--   Héroes del Silencio, Senderos de traición, Rosalía.
-- * Special characters that must match literally (Task 20): AC/DC (slash),
--   apostrophes (Guns N' Roses, What's Going On, Bags' Groove...), "100%
--   Colombian" (percent and apostrophe in one row), Impulse! and Art Blakey &
--   The Jazz Messengers, double quotes in Juan Peña "El Lebrijano".
-- * Years on the filter boundaries of issue #10 (Task 19): 1969 (2 rows),
--   1970 (2), 1975 (2), 1980 (4) and 1981 (1), so the range 1970-1980 has rows
--   on both bounds and rows just outside them. Catalogue span: 1954 to 2018.
-- * Same artist on several labels: Miles Davis (Columbia, Prestige, Blue Note),
--   AC/DC (Atlantic, Albert Productions), Joy Division (Factory, Enigma),
--   The Beatles (Apple, Parlophone).
-- * Stock 0 (sold out) and stock 1 (last copy) on several rows each.
-- * Every format (LP, EP, SINGLE); prices with significant trailing zeros
--   (19.90, 25.00) so a serialiser that drops them is visible (plan, bug v2).
--
-- Prices and stock are invented; titles, years and labels are the original
-- releases as far as practical.
INSERT INTO record (artist, title, year, label, style, format, price, stock) VALUES
    -- Jazz (23 rows)
    ('Miles Davis', 'Kind of Blue', 1959, 'Columbia', 'Jazz', 'LP', 24.90, 12),
    ('Miles Davis', 'Bags'' Groove', 1957, 'Prestige', 'Jazz', 'LP', 22.50, 4),
    ('Miles Davis', 'Miles Davis Volume 1', 1956, 'Blue Note', 'Jazz', 'LP', 27.00, 3),
    ('Miles Davis', 'Bitches Brew', 1970, 'Columbia', 'Jazz', 'LP', 32.00, 6),
    ('John Coltrane', 'A Love Supreme', 1965, 'Impulse!', 'Jazz', 'LP', 26.90, 8),
    ('John Coltrane', 'Blue Train', 1958, 'Blue Note', 'Jazz', 'LP', 29.90, 1),
    ('Art Blakey & The Jazz Messengers', 'Moanin''', 1959, 'Blue Note', 'Jazz', 'LP', 25.50, 5),
    ('Herbie Hancock', 'Maiden Voyage', 1965, 'Blue Note', 'Jazz', 'LP', 24.00, 7),
    ('Herbie Hancock', 'Head Hunters', 1973, 'Columbia', 'Jazz', 'LP', 23.90, 0),
    ('Thelonious Monk', 'Brilliant Corners', 1957, 'Riverside', 'Jazz', 'LP', 21.90, 2),
    ('Bill Evans Trio', 'Waltz for Debby', 1962, 'Riverside', 'Jazz', 'LP', 22.90, 6),
    ('Charles Mingus', 'Mingus Ah Um', 1959, 'Columbia', 'Jazz', 'LP', 23.50, 9),
    ('The Dave Brubeck Quartet', 'Time Out', 1959, 'Columbia', 'Jazz', 'LP', 19.90, 15),
    ('The Dave Brubeck Quartet', 'Take Five', 1959, 'Columbia', 'Jazz', 'SINGLE', 9.90, 3),
    ('Lee Morgan', 'The Sidewinder', 1964, 'Blue Note', 'Jazz', 'LP', 26.50, 3),
    ('Wayne Shorter', 'Speak No Evil', 1966, 'Blue Note', 'Jazz', 'LP', 27.50, 2),
    ('Cannonball Adderley', 'Somethin'' Else', 1958, 'Blue Note', 'Jazz', 'LP', 28.00, 4),
    ('Keith Jarrett', 'The Köln Concert', 1975, 'ECM', 'Jazz', 'LP', 30.00, 5),
    ('Pat Metheny Group', 'American Garage', 1979, 'ECM', 'Jazz', 'LP', 18.90, 3),
    ('Weather Report', 'Heavy Weather', 1977, 'Columbia', 'Jazz', 'LP', 20.90, 6),
    ('Chet Baker', 'Chet Baker Sings', 1954, 'Pacific Jazz', 'Jazz', 'LP', 21.00, 2),
    ('Sonny Rollins', 'Saxophone Colossus', 1956, 'Prestige', 'Jazz', 'LP', 23.00, 0),
    ('Horace Silver', 'Song for My Father', 1965, 'Blue Note', 'Jazz', 'LP', 25.90, 4),
    -- Flamenco (8 rows)
    ('Camarón de la Isla', 'La leyenda del tiempo', 1979, 'Philips', 'Flamenco', 'LP', 29.00, 1),
    ('Camarón de la Isla', 'Soy gitano', 1989, 'Philips', 'Flamenco', 'LP', 24.50, 0),
    ('Paco de Lucía', 'Fuente y caudal', 1973, 'Philips', 'Flamenco', 'LP', 22.00, 3),
    ('Paco de Lucía', 'Almoraima', 1976, 'Philips', 'Flamenco', 'LP', 21.50, 2),
    ('Juan Peña "El Lebrijano"', 'Persecución', 1976, 'Philips', 'Flamenco', 'LP', 26.00, 2),
    ('Enrique Morente', 'Omega', 1996, 'El Europeo Música', 'Flamenco', 'LP', 34.90, 1),
    ('Niña Pastori', 'Entre dos puertos', 1995, 'Ariola', 'Flamenco', 'LP', 19.50, 5),
    ('Rosalía', 'El mal querer', 2018, 'Columbia', 'Flamenco', 'LP', 27.90, 8),
    -- Rock (20 rows)
    ('AC/DC', 'Back in Black', 1980, 'Atlantic', 'Rock', 'LP', 24.90, 10),
    ('AC/DC', 'Highway to Hell', 1979, 'Atlantic', 'Rock', 'LP', 23.90, 4),
    ('AC/DC', 'Let There Be Rock', 1977, 'Albert Productions', 'Rock', 'LP', 22.90, 0),
    ('Led Zeppelin', 'Led Zeppelin II', 1969, 'Atlantic', 'Rock', 'LP', 26.90, 5),
    ('The Beatles', 'Abbey Road', 1969, 'Apple', 'Rock', 'LP', 28.90, 7),
    ('The Beatles', 'Twist and Shout', 1963, 'Parlophone', 'Rock', 'EP', 15.90, 1),
    ('The Rolling Stones', 'Sticky Fingers', 1971, 'Rolling Stones Records', 'Rock', 'LP', 25.90, 3),
    ('Pink Floyd', 'The Dark Side of the Moon', 1973, 'Harvest', 'Rock', 'LP', 29.90, 9),
    ('Black Sabbath', 'Paranoid', 1970, 'Vertigo', 'Rock', 'LP', 24.50, 2),
    ('The Clash', 'London Calling', 1979, 'CBS', 'Rock', 'LP', 27.50, 4),
    ('Joy Division', 'An Ideal for Living', 1978, 'Enigma', 'Rock', 'EP', 18.00, 0),
    ('Joy Division', 'Closer', 1980, 'Factory', 'Rock', 'LP', 23.00, 1),
    ('Joy Division', 'Love Will Tear Us Apart', 1980, 'Factory', 'Rock', 'SINGLE', 11.50, 0),
    ('Talking Heads', 'Remain in Light', 1980, 'Sire', 'Rock', 'LP', 22.50, 3),
    ('Queen', 'Bohemian Rhapsody', 1975, 'EMI', 'Rock', 'SINGLE', 12.90, 2),
    ('Television', 'Marquee Moon', 1977, 'Elektra', 'Rock', 'LP', 22.00, 1),
    ('Guns N'' Roses', 'Appetite for Destruction', 1987, 'Geffen', 'Rock', 'LP', 24.90, 6),
    ('The Cure', 'Disintegration', 1989, 'Fiction', 'Rock', 'LP', 24.00, 3),
    ('Héroes del Silencio', 'Senderos de traición', 1990, 'EMI', 'Rock', 'LP', 23.50, 2),
    ('Nirvana', 'Nevermind', 1991, 'DGC', 'Rock', 'LP', 21.90, 11),
    -- Soul and Pop (7 rows)
    ('Aretha Franklin', 'I Never Loved a Man the Way I Love You', 1967, 'Atlantic', 'Soul', 'LP', 23.50, 3),
    ('Marvin Gaye', 'What''s Going On', 1971, 'Tamla', 'Soul', 'LP', 24.90, 5),
    ('Curtis Mayfield', 'Super Fly', 1972, 'Curtom', 'Soul', 'LP', 22.90, 4),
    ('Stevie Wonder', 'Songs in the Key of Life', 1976, 'Tamla', 'Soul', 'LP', 32.90, 2),
    ('Michael Jackson', 'Off the Wall', 1979, 'Epic', 'Pop', 'LP', 21.90, 6),
    ('Michael Jackson', 'Thriller', 1982, 'Epic', 'Pop', 'LP', 22.90, 14),
    ('Prince', 'Sign o'' the Times', 1987, 'Paisley Park', 'Pop', 'LP', 31.00, 2),
    -- Electronic (5 rows)
    ('Kraftwerk', 'Trans-Europe Express', 1977, 'Kling Klang', 'Electronic', 'LP', 24.50, 3),
    ('Kraftwerk', 'Computer World', 1981, 'Kling Klang', 'Electronic', 'LP', 23.50, 2),
    ('New Order', 'Blue Monday', 1983, 'Factory', 'Electronic', 'SINGLE', 14.90, 4),
    ('Daft Punk', 'Homework', 1997, 'Virgin', 'Electronic', 'LP', 26.90, 5),
    ('Radiohead', 'Kid A', 2000, 'Parlophone', 'Electronic', 'LP', 29.50, 8),
    -- Hip Hop (3 rows)
    ('Beastie Boys', 'Paul''s Boutique', 1989, 'Capitol', 'Hip Hop', 'LP', 24.00, 0),
    ('A Tribe Called Quest', 'The Low End Theory', 1991, 'Jive', 'Hip Hop', 'LP', 25.00, 3),
    ('Fun Lovin'' Criminals', '100% Colombian', 1998, 'Chrysalis', 'Hip Hop', 'LP', 22.00, 1);
