CREATE TABLE IF NOT EXISTS statuses (
    id SMALLINT PRIMARY KEY,
    name VARCHAR(20) NOT NULL UNIQUE,
    CONSTRAINT chk_status_name CHECK (name IN ('Активна', 'Выполнена'))
);

CREATE TABLE IF NOT EXISTS categories (
    id SMALLINT PRIMARY KEY,
    name VARCHAR(20) NOT NULL UNIQUE,
    CONSTRAINT chk_category_name CHECK (name IN ('Учёба', 'Работа', 'Личное'))
);

INSERT INTO
    statuses (id, name)
VALUES
    (1, 'Активна'),
    (2, 'Выполнена')
ON CONFLICT DO NOTHING;

INSERT INTO
    categories (id, name)
VALUES
    (1, 'Учёба'),
    (2, 'Работа'),
    (3, 'Личное')
ON CONFLICT DO NOTHING;

CREATE TABLE IF NOT EXISTS tasks (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    description VARCHAR(1000),
    due_date DATE,
    status_id SMALLINT NOT NULL DEFAULT 1,
    category_id SMALLINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_tasks_title_not_blank CHECK (length(btrim(title)) > 0),
    CONSTRAINT fk_tasks_status FOREIGN KEY (status_id) REFERENCES statuses(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_tasks_category FOREIGN KEY (category_id) REFERENCES categories(id) ON UPDATE RESTRICT ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_tasks_status_id ON tasks (status_id);

CREATE INDEX IF NOT EXISTS idx_tasks_category_id ON tasks (category_id);

CREATE INDEX IF NOT EXISTS idx_tasks_due_date ON tasks (due_date ASC NULLS LAST);

-- Для главного экрана будет что-то такое:
-- SELECT t.id, t.title, t.description, t.due_date, s.name AS status, c.name AS category from tasks t
-- JOIN statuses s ON s.id = t.status_id
-- LEFT JOIN categories c ON c.id = t.category_id
-- ORDER BY t.due_date ASC NULLS LAST, t.id ASC;