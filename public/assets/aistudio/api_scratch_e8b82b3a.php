<?php
header('Content-Type: application/json');
require 'db_connect.php';

// Check login and get user ID
$current_user_id = require_login();

$response = [
    'success' => false,
    'message' => '',
    'prize_won' => 0,
    'new_points' => 0,
    'cards_left' => 0
];

try {
    $pdo->beginTransaction();

    // 1. Check if user has scratch cards left
    $stmt = $pdo->prepare("SELECT scratch_cards_left, points FROM users WHERE user_id = ? FOR UPDATE");
    $stmt->execute([$current_user_id]);
    $user = $stmt->fetch();

    if (!$user) {
        throw new Exception("User data error.", 404);
    }

    if ($user['scratch_cards_left'] <= 0) {
        $response['message'] = 'No scratch cards left for today!';
        $response['cards_left'] = 0;
        $pdo->rollBack();
        echo json_encode($response);
        exit;
    }

    // 2. Determine prize (e.g., random amount, or 0 for no win)
    $prizes = [0, 10, 20, 50, 100]; // Possible prize amounts, 0 means no win
    $prize_won = $prizes[array_rand($prizes)];

    // 3. Update user data
    $new_cards_left = $user['scratch_cards_left'] - 1;
    $new_points = $user['points'] + $prize_won;

    $update_stmt = $pdo->prepare("UPDATE users SET points = ?, scratch_cards_left = ?, last_scratch_time = NOW() WHERE user_id = ?");
    $update_stmt->execute([$new_points, $new_cards_left, $current_user_id]);

    // 4. Log activity
    $log_desc = ($prize_won > 0) ? "Won {$prize_won} Points from Scratch Card" : "Scratch Card result: No Win";
    $log_type = ($prize_won > 0) ? 'scratch_win' : 'scratch_loss';
    $log_stmt = $pdo->prepare("INSERT INTO activity_log (user_id, activity_type, description, points_change) VALUES (?, ?, ?, ?)");
    $log_stmt->execute([$current_user_id, $log_type, $log_desc, $prize_won]);

    // 5. Commit transaction
    $pdo->commit();

    // 6. Prepare response
    $response['success'] = true;
    $response['message'] = ($prize_won > 0) ? "You won {$prize_won} points!" : "Better luck next time!";
    $response['prize_won'] = $prize_won;
    $response['new_points'] = $new_points;
    $response['cards_left'] = $new_cards_left;

} catch (PDOException $e) {
    $pdo->rollBack();
    $response['message'] = 'DB error during scratch.';
    http_response_code(500);
} catch (Exception $e) {
    if ($pdo->inTransaction()) $pdo->rollBack();
    $response['message'] = $e->getMessage();
    http_response_code(500);
}

echo json_encode($response);
?>