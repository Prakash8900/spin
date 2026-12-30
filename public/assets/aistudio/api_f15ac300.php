<?php
// admin/api.php (Updated)
session_start();
if (!isset($_SESSION['admin_logged_in']) || $_SESSION['admin_logged_in'] !== true) {
    header('Content-Type: application/json');
    http_response_code(403);
    echo json_encode(['success' => false, 'message' => 'Unauthorized']);
    exit;
}

require '../db_connect.php';
$action = $_POST['action'] ?? '';

switch ($action) {
    case 'get_dashboard_data': getDashboardData($pdo); break;
    case 'get_all_users': getAllUsers($pdo); break; // New action
    case 'process_withdrawal': processWithdrawal($pdo); break;
    case 'find_user': findUser($pdo); break;
    case 'update_points': updatePoints($pdo); break;
    default: echo json_encode(['success' => false, 'message' => 'Invalid action']);
}

function getDashboardData($pdo) {
    $stmt_users = $pdo->query("SELECT COUNT(*) as count FROM users");
    $total_users = $stmt_users->fetchColumn();

    $stmt_pending = $pdo->query("SELECT COUNT(*) as count FROM withdrawals WHERE status = 'pending'");
    $pending_count = $stmt_pending->fetchColumn();

    $stmt_requests = $pdo->query("SELECT w.*, u.username FROM withdrawals w JOIN users u ON w.user_id = u.user_id WHERE w.status = 'pending' ORDER BY w.request_timestamp ASC");
    $requests = $stmt_requests->fetchAll();

    echo json_encode(['success' => true, 'total_users' => $total_users, 'pending_count' => $pending_count, 'requests' => $requests]);
}

// New function to get all users
function getAllUsers($pdo) {
    $stmt = $pdo->query("SELECT user_id, username, points, created_at FROM users ORDER BY user_id DESC");
    $users = $stmt->fetchAll();
    echo json_encode(['success' => true, 'users' => $users]);
}

function processWithdrawal($pdo) {
    // This function remains the same as before
    $id = $_POST['id'] ?? 0;
    $status = $_POST['status'] ?? '';
    $reason = $_POST['reason'] ?? 'Your withdrawal has been processed.';

    if (empty($id) || !in_array($status, ['approved', 'rejected'])) {
        echo json_encode(['success' => false, 'message' => 'Invalid data provided.']);
        return;
    }

    $pdo->beginTransaction();
    try {
        $stmt_req = $pdo->prepare("SELECT * FROM withdrawals WHERE withdrawal_id = ? AND status = 'pending'");
        $stmt_req->execute([$id]);
        $request = $stmt_req->fetch();

        if (!$request) { throw new Exception("Request not found or already processed."); }

        $log_type = "withdrawal_{$status}";
        $log_message = "Your withdrawal of {$request['amount_points']} points was {$status}.";
        
        $update_stmt = $pdo->prepare("UPDATE withdrawals SET status = ?, processed_timestamp = NOW(), admin_notes = ? WHERE withdrawal_id = ?");
        $update_stmt->execute([$status, $reason, $id]);
        
        if ($status === 'rejected') {
            $refund_stmt = $pdo->prepare("UPDATE users SET points = points + ? WHERE user_id = ?");
            $refund_stmt->execute([$request['amount_points'], $request['user_id']]);
            $log_message .= " Reason: {$reason}";
        }
        
        $log_stmt = $pdo->prepare("INSERT INTO activity_log (user_id, activity_type, description) VALUES (?, ?, ?)");
        $log_stmt->execute([$request['user_id'], $log_type, $log_message]);

        $pdo->commit();
        echo json_encode(['success' => true, 'message' => "Request #{$id} has been {$status}."]);
    } catch (Exception $e) {
        $pdo->rollBack();
        echo json_encode(['success' => false, 'message' => 'Error: ' . $e->getMessage()]);
    }
}

// findUser and updatePoints functions remain the same
function findUser($pdo) {
    $username = $_POST['username'] ?? '';
    if (empty($username)) { echo json_encode(['success' => false, 'message' => 'Username cannot be empty.']); return; }
    $stmt = $pdo->prepare("SELECT user_id, username, points FROM users WHERE username = ?");
    $stmt->execute([$username]);
    $user = $stmt->fetch();
    if ($user) { echo json_encode(['success' => true, 'user' => $user]); } 
    else { echo json_encode(['success' => false, 'message' => 'User not found.']); }
}
function updatePoints($pdo) {
    $user_id = $_POST['user_id'] ?? 0;
    $points = filter_var($_POST['points'] ?? 0, FILTER_VALIDATE_INT);
    if (empty($user_id) || $points === false) { echo json_encode(['success' => false, 'message' => 'Invalid user or points value.']); return; }
    $pdo->beginTransaction();
    try {
        $update_stmt = $pdo->prepare("UPDATE users SET points = points + ? WHERE user_id = ?");
        $update_stmt->execute([$points, $user_id]);
        $log_desc = ($points > 0) ? "Admin credited {$points} points." : "Admin deducted " . abs($points) . " points.";
        $log_stmt = $pdo->prepare("INSERT INTO activity_log (user_id, activity_type, description, points_change) VALUES (?, 'admin_update', ?, ?)");
        $log_stmt->execute([$user_id, $log_desc, $points]);
        $stmt_new_points = $pdo->prepare("SELECT points FROM users WHERE user_id = ?");
        $stmt_new_points->execute([$user_id]);
        $new_total = $stmt_new_points->fetchColumn();
        $pdo->commit();
        echo json_encode(['success' => true, 'message' => "Points updated.", 'new_points' => $new_total]);
    } catch(Exception $e) {
        $pdo->rollBack();
        echo json_encode(['success' => false, 'message' => 'Error: ' . $e->getMessage()]);
    }
}
?>