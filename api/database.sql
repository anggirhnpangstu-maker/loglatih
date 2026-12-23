-- LogLatih v2: database MySQL/MariaDB untuk XAMPP (phpMyAdmin).
-- Cara pakai: phpMyAdmin -> tab SQL (atau Import) -> jalankan seluruh isi file ini.
-- PERHATIAN: baris DROP DATABASE di bawah menghapus database "loglatih" lama beserta isinya.

DROP DATABASE IF EXISTS loglatih;
CREATE DATABASE loglatih CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE loglatih;

-- Kolom "urut" menjaga urutan data sesuai waktu dimasukkan (dibaca aplikasi lewat ORDER BY urut).

CREATE TABLE users (
  id            VARCHAR(40)  NOT NULL,
  urut          BIGINT       NOT NULL AUTO_INCREMENT,
  username      VARCHAR(50)  NOT NULL,
  nama          VARCHAR(100) NOT NULL,
  salt          VARCHAR(100) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  dibuat        VARCHAR(30)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_users_urut (urut),
  UNIQUE KEY uq_users_username (username)
) ENGINE=InnoDB;

CREATE TABLE exercises (
  id         VARCHAR(40)  NOT NULL,
  urut       BIGINT       NOT NULL AUTO_INCREMENT,
  nama       VARCHAR(100) NOT NULL,
  otot_utama VARCHAR(20)  NOT NULL,
  satuan     VARCHAR(10)  NOT NULL DEFAULT 'kg',
  custom     TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uq_exercises_urut (urut)
) ENGINE=InnoDB;

CREATE TABLE sessions (
  id           VARCHAR(40) NOT NULL,
  urut         BIGINT      NOT NULL AUTO_INCREMENT,
  tanggal      DATE        NOT NULL,
  catatan      TEXT        NOT NULL,
  durasi_menit INT         NOT NULL DEFAULT 0,
  energi       TINYINT     NOT NULL DEFAULT 2,   -- 1 rendah, 2 normal, 3 tinggi
  user_id      VARCHAR(40) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_sessions_urut (urut),
  KEY idx_sessions_user (user_id),
  CONSTRAINT fk_sessions_user FOREIGN KEY (user_id)
    REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE sets (
  id          VARCHAR(40)  NOT NULL,
  urut        BIGINT       NOT NULL AUTO_INCREMENT,
  session_id  VARCHAR(40)  NOT NULL,
  exercise_id VARCHAR(40)  NOT NULL,
  set_ke      INT          NOT NULL,
  repetisi    INT          NOT NULL,
  beban       DOUBLE NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_sets_urut (urut),
  KEY idx_sets_session (session_id),
  KEY idx_sets_exercise (exercise_id),
  CONSTRAINT fk_sets_session  FOREIGN KEY (session_id)
    REFERENCES sessions(id)  ON DELETE CASCADE,
  CONSTRAINT fk_sets_exercise FOREIGN KEY (exercise_id)
    REFERENCES exercises(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE records (
  user_id     VARCHAR(40)  NOT NULL,
  exercise_id VARCHAR(40)  NOT NULL,
  urut        BIGINT       NOT NULL AUTO_INCREMENT,
  rekor_beban DOUBLE NOT NULL,
  est_1rm     DOUBLE NOT NULL,
  tanggal     DATE         NOT NULL,
  PRIMARY KEY (user_id, exercise_id),
  UNIQUE KEY uq_records_urut (urut),
  KEY idx_records_exercise (exercise_id),
  CONSTRAINT fk_records_user     FOREIGN KEY (user_id)
    REFERENCES users(id)     ON DELETE CASCADE,
  CONSTRAINT fk_records_exercise FOREIGN KEY (exercise_id)
    REFERENCES exercises(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Satu baris per akun: id diisi dengan id akun.
CREATE TABLE settings (
  id                   VARCHAR(40)  NOT NULL,
  urut                 BIGINT       NOT NULL AUTO_INCREMENT,
  target_sesi_mingguan INT          NOT NULL DEFAULT 4,
  kenaikan_beban       DOUBLE NOT NULL DEFAULT 2.50,
  target_repetisi      INT          NOT NULL DEFAULT 8,
  tema                 VARCHAR(10)  NOT NULL DEFAULT 'sistem',  -- sistem, terang, gelap
  music_app            VARCHAR(50)  NOT NULL DEFAULT '',
  music_label          VARCHAR(100) NOT NULL DEFAULT '',
  playlist_url         VARCHAR(500) NOT NULL DEFAULT '',
  PRIMARY KEY (id),
  UNIQUE KEY uq_settings_urut (urut)
) ENGINE=InnoDB;

-- Data awal: 25 gerakan bawaan (sama dengan SeedData.kt).
INSERT INTO exercises (id, nama, otot_utama, satuan, custom) VALUES
('ex_01', 'Bench Press',            'DADA',     'kg',    0),
('ex_02', 'Incline Dumbbell Press', 'DADA',     'kg',    0),
('ex_03', 'Push Up',                'DADA',     'kg',    0),
('ex_04', 'Cable Fly',              'DADA',     'kg',    0),
('ex_05', 'Deadlift',               'PUNGGUNG', 'kg',    0),
('ex_06', 'Pull Up',                'PUNGGUNG', 'kg',    0),
('ex_07', 'Barbell Row',            'PUNGGUNG', 'kg',    0),
('ex_08', 'Lat Pulldown',           'PUNGGUNG', 'kg',    0),
('ex_09', 'Overhead Press',         'BAHU',     'kg',    0),
('ex_10', 'Lateral Raise',          'BAHU',     'kg',    0),
('ex_11', 'Face Pull',              'BAHU',     'kg',    0),
('ex_12', 'Barbell Curl',           'LENGAN',   'kg',    0),
('ex_13', 'Hammer Curl',            'LENGAN',   'kg',    0),
('ex_14', 'Triceps Pushdown',       'LENGAN',   'kg',    0),
('ex_15', 'Skull Crusher',          'LENGAN',   'kg',    0),
('ex_16', 'Squat',                  'KAKI',     'kg',    0),
('ex_17', 'Leg Press',              'KAKI',     'kg',    0),
('ex_18', 'Romanian Deadlift',      'KAKI',     'kg',    0),
('ex_19', 'Lunge',                  'KAKI',     'kg',    0),
('ex_20', 'Calf Raise',             'KAKI',     'kg',    0),
('ex_21', 'Plank',                  'PERUT',    'detik', 0),
('ex_22', 'Crunch',                 'PERUT',    'kg',    0),
('ex_23', 'Hanging Leg Raise',      'PERUT',    'kg',    0),
('ex_24', 'Lari',                   'KARDIO',   'km',    0),
('ex_25', 'Bersepeda',              'KARDIO',   'km',    0);

-- Query contoh untuk demo di phpMyAdmin (jalankan satu per satu):
-- SELECT username, nama, dibuat FROM users;
--
-- SELECT u.username, s.tanggal, SUM(st.repetisi * st.beban) AS volume
-- FROM sessions s JOIN users u ON u.id = s.user_id JOIN sets st ON st.session_id = s.id
-- GROUP BY s.id, u.username, s.tanggal ORDER BY s.tanggal DESC;
--
-- SELECT u.username, e.nama, r.rekor_beban, r.est_1rm, r.tanggal
-- FROM records r JOIN users u ON u.id = r.user_id JOIN exercises e ON e.id = r.exercise_id;
