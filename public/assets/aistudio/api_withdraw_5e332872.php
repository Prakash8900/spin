<?php
// api_withdraw.php (Corrected Version)
header('Content-Type: application/json');
require 'db_connect.php';

$current_user_id = require_login();
$input = json_decode(file_get_contents('php://input'), true);

$response = ['success' => false, 'message' => ''];

$amount = filter_var($input['amount'] ?? 0, FILTER_VALIDATE_INT);
$method = htmlspecialchars($input['method'] ?? '');
$details = htmlspecialchars($input['details'] ?? '');

if ($amount < 100) {
    $response['message'] = 'Withdrawal amount must be at least 100 points.';
    echo json_encode($response);
    exit;
}

try {
    $pdo->beginTransaction();

    // Step 1: Lock user row and check if they have enough points
    $stmt = $pdo->prepare("SELECT points FROM users WHERE user_id = ? FOR UPDATE");
    $stmt->execute([$current_user_id]);
    $user = $stmt->fetch();

    if (!$user || $user['points'] < $amount) {
        $response['message'] = 'Insufficient points for this withdrawal.';
        $pdo->rollBack();
        echo json_encode($response);
        exit;
    }

    // Step 2: Deduct points from the user's account immediately
    $update_points_stmt = $pdo->prepare("UPDATE users SET points = points - ? WHERE user_id = ?");
    $update_points_stmt->execute([$amount, $current_user_id]);

    // Step 3: Insert the request into the withdrawals table
    $insert_stmt = $pdo->prepare(
        "INSERT INTO withdrawals (user_id, amount_points, method, details, status) VALUES (?, ?, ?, ?, 'pending')"
    );
    $insert_stmt->execute([$current_user_id, $amount, $method, $details]);

    // Step 4: Log the submission in activity log
    $log_desc = "Submitted a withdrawal request for {$amount} points. Points are now on hold.";
    $log_stmt = $pdo->prepare("INSERT INTO activity_log (user_id, activity_type, description, points_change) VALUES (?, ?, ?, ?)");
    $log_stmt->execute([$current_user_id, 'withdrawal_request', $log_desc, -$amount]);

    $pdo->commit();

    $response['success'] = true;
    $response['message'] = "Withdrawal request for {$amount} points submitted! Admin will review it shortly.";

} catch (Exception $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    $response['message'] = 'An error occurred: ' . $e->getMessage();
    http_response_code(500);
}

echo json_encode($response);
?>