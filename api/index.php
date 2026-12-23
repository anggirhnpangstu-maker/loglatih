<?php
// API LogLatih: jembatan antara aplikasi Android dan database MySQL di XAMPP.
//
//   GET  index.php?r=ping            -> {"ok":true}  (cek koneksi ke database)
//   GET  index.php?r=load&t=<tabel>  -> {"rows":[ ... ]}
//   POST index.php?r=save&t=<tabel>  body {"rows":[...], "delete":[[kunci],...]}
//                                    -> upsert baris, lalu hapus baris yang diminta
//
// Semua permintaan wajib membawa header X-API-Key yang sama dengan config.php.

header('Content-Type: application/json; charset=utf-8');

$config = require __DIR__ . '/config.php';

function fail(int $code, string $msg): void {
    http_response_code($code);
    echo json_encode(['ok' => false, 'error' => $msg], JSON_UNESCAPED_UNICODE);
    exit;
}

// Definisi tabel: kolom (s = teks, i = bilangan bulat, f = desimal) dan kunci utama.
$TABLES = [
    'users' => [
        'pk' => ['id'],
        'cols' => ['id' => 's', 'username' => 's', 'nama' => 's', 'salt' => 's', 'password_hash' => 's', 'dibuat' => 's'],
    ],
    'exercises' => [
        'pk' => ['id'],
        'cols' => ['id' => 's', 'nama' => 's', 'otot_utama' => 's', 'satuan' => 's', 'custom' => 'i'],
    ],
    'sessions' => [
        'pk' => ['id'],
        'cols' => ['id' => 's', 'tanggal' => 's', 'catatan' => 's', 'durasi_menit' => 'i', 'energi' => 'i', 'user_id' => 's'],
    ],
    'sets' => [
        'pk' => ['id'],
        'cols' => ['id' => 's', 'session_id' => 's', 'exercise_id' => 's', 'set_ke' => 'i', 'repetisi' => 'i', 'beban' => 'f'],
    ],
    'records' => [
        'pk' => ['user_id', 'exercise_id'],
        'cols' => ['user_id' => 's', 'exercise_id' => 's', 'rekor_beban' => 'f', 'est_1rm' => 'f', 'tanggal' => 's'],
    ],
    'settings' => [
        'pk' => ['id'],
        'cols' => ['id' => 's', 'target_sesi_mingguan' => 'i', 'kenaikan_beban' => 'f', 'target_repetisi' => 'i',
                   'tema' => 's', 'music_app' => 's', 'music_label' => 's', 'playlist_url' => 's'],
    ],
];

function cast($value, string $type) {
    if ($type === 'i') return (int)$value;
    if ($type === 'f') return (float)$value;
    return (string)$value;
}

// --- Autentikasi kunci API ---
$key = $_SERVER['HTTP_X_API_KEY'] ?? '';
if (!hash_equals($config['api_key'], $key)) {
    fail(401, 'Kunci API salah');
}

$route = $_GET['r'] ?? '';
$table = $_GET['t'] ?? '';

try {
    $pdo = new PDO(
        "mysql:host={$config['db_host']};dbname={$config['db_name']};charset=utf8mb4",
        $config['db_user'], $config['db_pass'],
        [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_EMULATE_PREPARES => false,
         PDO::MYSQL_ATTR_FOUND_ROWS => true]
    );
} catch (PDOException $e) {
    fail(500, 'Tidak bisa terhubung ke database: ' . $e->getMessage());
}

if ($route === 'ping') {
    echo json_encode(['ok' => true]);
    exit;
}

if (!isset($TABLES[$table])) {
    fail(400, 'Tabel tidak dikenal');
}
$def = $TABLES[$table];
$cols = array_keys($def['cols']);

try {
    if ($route === 'load' && $_SERVER['REQUEST_METHOD'] === 'GET') {
        $stmt = $pdo->query('SELECT `' . implode('`,`', $cols) . "` FROM `$table` ORDER BY urut");
        $rows = [];
        foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $row) {
            $out = [];
            foreach ($def['cols'] as $c => $t) $out[$c] = cast($row[$c], $t);
            $rows[] = $out;
        }
        echo json_encode(['ok' => true, 'rows' => $rows], JSON_UNESCAPED_UNICODE);
        exit;
    }

    if ($route === 'save' && $_SERVER['REQUEST_METHOD'] === 'POST') {
        $body = json_decode(file_get_contents('php://input'), true);
        if (!is_array($body)) fail(400, 'Isi permintaan bukan JSON');
        $rows = $body['rows'] ?? [];
        $del = $body['delete'] ?? [];
        if (!is_array($rows) || !is_array($del)) fail(400, 'Format rows atau delete salah');

        // Simpan baris: UPDATE berdasarkan kunci utama dulu, bila tidak ada barisnya baru INSERT.
        // (Tidak memakai ON DUPLICATE KEY UPDATE karena itu juga aktif untuk kunci unik lain,
        // misalnya username, sehingga username kembar bisa menimpa akun orang lain.)
        $placeholders = implode(',', array_fill(0, count($cols), '?'));
        $setCols = array_values(array_diff($cols, $def['pk']));
        $whereSql = implode(' AND ', array_map(fn($c) => "`$c`=?", $def['pk']));
        $update = $pdo->prepare('UPDATE `' . $table . '` SET ' . implode(',', array_map(fn($c) => "`$c`=?", $setCols)) . " WHERE $whereSql");
        $insert = $pdo->prepare('INSERT INTO `' . $table . '` (`' . implode('`,`', $cols) . "`) VALUES ($placeholders)");

        $delete = $pdo->prepare("DELETE FROM `$table` WHERE $whereSql");

        $pdo->beginTransaction();
        foreach ($rows as $row) {
            if (!is_array($row)) throw new InvalidArgumentException('Baris tidak valid');
            $v = [];
            foreach ($def['cols'] as $c => $t) {
                if (!array_key_exists($c, $row)) throw new InvalidArgumentException("Kolom $c kosong");
                $v[$c] = cast($row[$c], $t);
            }
            $update->execute(array_merge(
                array_map(fn($c) => $v[$c], $setCols),
                array_map(fn($c) => $v[$c], $def['pk'])
            ));
            if ($update->rowCount() === 0) {
                $insert->execute(array_values($v));
            }
        }
        foreach ($del as $key) {
            if (!is_array($key) || count($key) !== count($def['pk'])) throw new InvalidArgumentException('Kunci hapus tidak valid');
            $delete->execute(array_map('strval', array_values($key)));
        }
        $pdo->commit();
        echo json_encode(['ok' => true, 'saved' => count($rows), 'deleted' => count($del)]);
        exit;
    }

    fail(400, 'Rute tidak dikenal');
} catch (InvalidArgumentException $e) {
    if ($pdo->inTransaction()) $pdo->rollBack();
    fail(400, $e->getMessage());
} catch (PDOException $e) {
    if ($pdo->inTransaction()) $pdo->rollBack();
    fail(500, 'Kesalahan database: ' . $e->getMessage());
}
