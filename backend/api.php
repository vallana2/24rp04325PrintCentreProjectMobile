<?php
/* ===== Campus Print Centre API (single file) =====
   Upload this file to your hosting "htdocs" together with the "uploads" folder.
   Edit the 5 constants below with the MySQL details from your hosting panel. */
define('DB_HOST', 'fdb1028.awardspace.net');
define('DB_NAME', '4807452_printcentre');
define('DB_USER', '4807452_printcentre');
define('DB_PASS', '');
define('TOKEN_SECRET', 'change-this-to-a-long-random-string');
define('MAX_PDF_BYTES', 10 * 1024 * 1024);

ini_set('display_errors', '0');
error_reporting(0);

function respond($ok, $data = [], $code = 200) {
    http_response_code($code);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode(array_merge(['success' => $ok], $data));
    exit;
}
function fail($msg, $code = 400) { respond(false, ['message' => $msg], $code); }

function db() {
    static $pdo = null;
    if ($pdo === null) {
        try {
            $pdo = new PDO('mysql:host=' . DB_HOST . ';dbname=' . DB_NAME . ';charset=utf8mb4', DB_USER, DB_PASS,
                [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC]);
        } catch (Exception $e) { fail('Database connection failed', 500); }
    }
    return $pdo;
}

function input() {
    static $in = null;
    if ($in === null) {
        $in = $_POST;
        $raw = file_get_contents('php://input');
        if ($raw !== '' && stripos($_SERVER['CONTENT_TYPE'] ?? '', 'json') !== false) {
            $j = json_decode($raw, true);
            if (is_array($j)) $in = array_merge($in, $j);
        }
    }
    return $in;
}

/* ---- stateless signed token (no extra column needed in users) ---- */
function b64u($s) { return rtrim(strtr(base64_encode($s), '+/', '-_'), '='); }
function b64d($s) { return base64_decode(strtr($s, '-_', '+/')); }
function make_token($u) {
    $p = $u['user_id'] . '|' . $u['role'] . '|' . (time() + 7 * 86400);
    return b64u($p) . '.' . hash_hmac('sha256', $p, TOKEN_SECRET);
}
function current_user() {
    $t = $_GET['token'] ?? ($_POST['token'] ?? '');
    $parts = explode('.', $t);
    if (count($parts) !== 2) fail('Please sign in first', 401);
    $p = b64d($parts[0]);
    if (!hash_equals(hash_hmac('sha256', $p, TOKEN_SECRET), $parts[1])) fail('Invalid session, sign in again', 401);
    $f = explode('|', $p);
    if (count($f) !== 3 || (int)$f[2] < time()) fail('Session expired, sign in again', 401);
    $st = db()->prepare('SELECT user_id, full_name, username, role FROM users WHERE user_id = ?');
    $st->execute([(int)$f[0]]);
    $u = $st->fetch();
    if (!$u) fail('Account not found', 401);
    return $u;
}
function require_role($u, $role) {
    if ($u['role'] !== $role) fail('You do not have permission for this action', 403);
}

/* ---- jobs ---- */
function job_select() {
    return 'SELECT p.request_id, p.requester_id, u.full_name AS requester_name, p.document_title, p.page_count,
            p.copies, p.print_mode, p.file_path, p.status, p.created_at, p.deleted_at
            FROM print_requests p JOIN users u ON u.user_id = p.requester_id ';
}
function fmt($r) {
    $labels = ['pending' => 'Pending', 'in_progress' => 'In Progress', 'ready' => 'Ready'];
    $cancelled = $r['deleted_at'] !== null;
    return [
        'id' => (int)$r['request_id'], 'requester_id' => (int)$r['requester_id'],
        'requester_name' => $r['requester_name'], 'document_title' => $r['document_title'],
        'page_count' => (int)$r['page_count'], 'copies' => (int)$r['copies'],
        'print_mode' => $r['print_mode'], 'status' => $r['status'],
        'status_label' => $cancelled ? 'Cancelled' : $labels[$r['status']],
        'cancelled' => $cancelled, 'has_file' => !empty($r['file_path']),
        'created_at' => $r['created_at'], 'deleted_at' => $r['deleted_at'],
    ];
}
function load_job($id, $user) {
    $st = db()->prepare(job_select() . 'WHERE p.request_id = ?');
    $st->execute([(int)$id]);
    $r = $st->fetch();
    if (!$r) fail('Job not found', 404);
    if ($user['role'] === 'staff_requester' && (int)$r['requester_id'] !== (int)$user['user_id'])
        fail('You can only access your own jobs', 403);
    return $r;
}
function job_fields() {
    if (empty($_POST) && empty($_FILES) && (int)($_SERVER['CONTENT_LENGTH'] ?? 0) > 0)
        fail('The file is larger than the server allows');
    $in = input();
    $title = trim($in['title'] ?? '');
    $pages = $in['page_count'] ?? '';
    $copies = $in['copies'] ?? '';
    $mode = $in['print_mode'] ?? '';
    if ($title === '' || strlen($title) > 255) fail('Document title is required (max 255 characters)');
    if (!ctype_digit((string)$pages) || (int)$pages < 1 || (int)$pages > 10000) fail('Page count must be a positive number');
    if (!ctype_digit((string)$copies) || (int)$copies < 1 || (int)$copies > 1000) fail('Copies must be a positive number');
    if (!in_array($mode, ['black_and_white', 'colour'], true)) fail('Choose black and white or colour');
    return [$title, (int)$pages, (int)$copies, $mode];
}
function save_pdf($required) {
    if (!isset($_FILES['pdf']) || $_FILES['pdf']['error'] === UPLOAD_ERR_NO_FILE) {
        if ($required) fail('Please select a PDF file');
        return null;
    }
    $f = $_FILES['pdf'];
    if ($f['error'] !== UPLOAD_ERR_OK) fail('Upload failed (file may be too large for the server)');
    if ($f['size'] > MAX_PDF_BYTES) fail('PDF is too large (max 10 MB)');
    $fh = fopen($f['tmp_name'], 'rb');
    $head = fread($fh, 5);
    fclose($fh);
    if ($head !== '%PDF-') fail('Only PDF files are allowed');
    $dir = __DIR__ . '/uploads';
    if (!is_dir($dir)) mkdir($dir, 0755, true);
    $name = bin2hex(random_bytes(16)) . '.pdf';
    if (!move_uploaded_file($f['tmp_name'], $dir . '/' . $name)) fail('Could not store the file', 500);
    return 'uploads/' . $name;
}

/* ---- routing ---- */
$action = $_GET['action'] ?? '';
$in = input();

switch ($action) {
    case '':
        respond(true, ['message' => 'Print Centre API is running']);

    case 'login':
        $st = db()->prepare('SELECT * FROM users WHERE username = ?');
        $st->execute([trim($in['username'] ?? '')]);
        $u = $st->fetch();
        if (!$u || !password_verify($in['password'] ?? '', $u['password_hash'])) fail('Invalid username or password', 401);
        respond(true, ['token' => make_token($u), 'user' => [
            'user_id' => (int)$u['user_id'], 'full_name' => $u['full_name'],
            'username' => $u['username'], 'role' => $u['role']]]);

    case 'list':
        $user = current_user();
        $hist = ($in['scope'] ?? 'active') === 'history';
        $sql = job_select() . 'WHERE p.deleted_at IS ' . ($hist ? 'NOT NULL' : 'NULL');
        $args = [];
        if ($user['role'] === 'staff_requester') { $sql .= ' AND p.requester_id = ?'; $args[] = $user['user_id']; }
        $sql .= ' ORDER BY p.created_at DESC, p.request_id DESC';
        $st = db()->prepare($sql);
        $st->execute($args);
        respond(true, ['jobs' => array_map('fmt', $st->fetchAll())]);

    case 'get':
        $user = current_user();
        respond(true, ['job' => fmt(load_job($in['id'] ?? 0, $user))]);

    case 'create':
        $user = current_user();
        require_role($user, 'staff_requester');
        list($title, $pages, $copies, $mode) = job_fields();
        $path = save_pdf(true);
        $st = db()->prepare('INSERT INTO print_requests (requester_id, document_title, page_count, copies, print_mode, file_path, status, created_at)
                             VALUES (?,?,?,?,?,?,\'pending\',NOW())');
        $st->execute([$user['user_id'], $title, $pages, $copies, $mode, $path]);
        respond(true, ['message' => 'Job submitted. Status: Pending', 'id' => (int)db()->lastInsertId()]);

    case 'update':
        $user = current_user();
        require_role($user, 'staff_requester');
        $job = load_job($in['id'] ?? 0, $user);
        if ($job['deleted_at'] !== null || $job['status'] !== 'pending') fail('Only your pending jobs can be edited', 409);
        list($title, $pages, $copies, $mode) = job_fields();
        $path = save_pdf(false);
        $sql = 'UPDATE print_requests SET document_title=?, page_count=?, copies=?, print_mode=?' . ($path ? ', file_path=?' : '') .
               ' WHERE request_id=? AND requester_id=? AND deleted_at IS NULL AND status=\'pending\'';
        $args = [$title, $pages, $copies, $mode];
        if ($path) $args[] = $path;
        array_push($args, $job['request_id'], $user['user_id']);
        $st = db()->prepare($sql);
        $st->execute($args);
        respond(true, ['message' => 'Job updated']);

    case 'cancel':
        $user = current_user();
        require_role($user, 'staff_requester');
        $job = load_job($in['id'] ?? 0, $user);
        // Soft delete only: keep row, file and requester relationship
        $st = db()->prepare('UPDATE print_requests SET deleted_at = NOW()
                             WHERE request_id=? AND requester_id=? AND deleted_at IS NULL AND status=\'pending\'');
        $st->execute([$job['request_id'], $user['user_id']]);
        if ($st->rowCount() === 0) fail('Only your pending jobs can be cancelled', 409);
        respond(true, ['message' => 'Job cancelled']);

    case 'status':
        $user = current_user();
        require_role($user, 'print_operator');
        $job = load_job($in['id'] ?? 0, $user);
        if ($job['deleted_at'] !== null) fail('Cancelled jobs cannot change status', 409);
        $next = ['pending' => 'in_progress', 'in_progress' => 'ready'];
        $new = $in['status'] ?? '';
        if (!isset($next[$job['status']]) || $next[$job['status']] !== $new) fail('Invalid status change', 409);
        $st = db()->prepare('UPDATE print_requests SET status=? WHERE request_id=? AND deleted_at IS NULL');
        $st->execute([$new, $job['request_id']]);
        respond(true, ['message' => 'Status updated']);

    case 'file':
        $user = current_user();
        $job = load_job($_GET['id'] ?? ($in['id'] ?? 0), $user);
        $full = realpath(__DIR__ . '/' . $job['file_path']);
        $base = realpath(__DIR__ . '/uploads');
        if (!$full || strpos($full, $base) !== 0 || !is_file($full)) fail('File not found', 404);
        $safe = preg_replace('/[^A-Za-z0-9_.-]+/', '_', $job['document_title']);
        header('Content-Type: application/pdf');
        header('Content-Disposition: inline; filename="' . $safe . '.pdf"');
        header('Content-Length: ' . filesize($full));
        readfile($full);
        exit;

    case 'register':
        $user = current_user();
        require_role($user, 'print_operator');
        $name = trim($in['full_name'] ?? '');
        $uname = trim($in['username'] ?? '');
        $pass = $in['password'] ?? '';
        if ($name === '' || strlen($name) > 100) fail('Full name is required');
        if (!preg_match('/^[A-Za-z0-9_.-]{3,50}$/', $uname)) fail('Username: 3-50 letters, digits, . _ -');
        if (strlen($pass) < 6) fail('Password must be at least 6 characters');
        $st = db()->prepare('SELECT 1 FROM users WHERE username = ?');
        $st->execute([$uname]);
        if ($st->fetch()) fail('That username is already taken', 409);
        $st = db()->prepare('INSERT INTO users (full_name, username, password_hash, role) VALUES (?,?,?,\'staff_requester\')');
        $st->execute([$name, $uname, password_hash($pass, PASSWORD_DEFAULT)]);
        respond(true, ['message' => 'Staff requester registered']);

    default:
        fail('Unknown action', 404);
}
