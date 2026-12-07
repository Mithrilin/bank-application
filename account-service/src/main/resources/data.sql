INSERT INTO accounts (login, name, birthdate, balance)
VALUES
    ('ivanov',  'Иванов Иван',   DATE '2001-01-01', 100),
    ('petrov',  'Петров Пётр',   DATE '1995-05-05', 200),
    ('sidorov', 'Сидоров Сидор', DATE '1990-10-10', 300)
ON CONFLICT (login) DO NOTHING;