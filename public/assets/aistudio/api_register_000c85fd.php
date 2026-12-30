<?php
header('Content-Type: application/json');
require 'db_connect.php';
require 'telegram_helper.php';

$response = ['success' => false, 'message' => ''];

$input = json_decode(file_get_contents('php://input'), true);

$username = $input['username'] ?? null;
$password = $input['password'] ?? null;
$confirmPassword = $input['confirmPassword'] ?? null;
$referralCode = trim($input['referralCode'] ?? '');

// --- Basic Input Validation ---
if (empty($username) || strlen($username) < 3 || strlen($username) > 50) {
    $response['message'] = 'Username must be between 3 and 50 characters.';
    echo json_encode($response);
    exit;
}
if (!preg_match('/^[a-zA-Z0-9_]+$/', $username)) {
    $response['message'] = 'Username can only contain letters, numbers, and underscores.';
    echo json_encode($response);
    exit;
}
if (empty($password) || strlen($password) < 6) {
    $response['message'] = 'Password must be at least 6 characters long.';
    echo json_encode($response);
    exit;
}
if ($password !== $confirmPassword) {
    $response['message'] = 'Passwords do not match.';
    echo json_encode($response);
    exit;
}

try {
    $pdo->beginTransaction();

    // Check if username already exists
    $stmt = $pdo->prepare("SELECT user_id FROM users WHERE username = ?");
    $stmt->execute([$username]);
    if ($stmt->fetch()) {
        $response['message'] = 'Username already taken. Please choose another.';
        $pdo->rollBack();
        echo json_encode($response);
        exit;
    }

    $password_hash = password_hash($password, PASSWORD_DEFAULT);
    $newUserReferralCode = strtoupper($username) . rand(100, 999);

    $insert_stmt = $pdo->prepare(
        "INSERT INTO users (username, password_hash, referral_code, spins_left, slots_tokens, scratch_cards_left) VALUES (?, ?, ?, ?, ?, ?)"
    );
    $default_spins = 5;
    $default_tokens = 10;
    $default_scratch = 3;
    $insert_stmt->execute([$username, $password_hash, $newUserReferralCode, $default_spins, $default_tokens, $default_scratch]);
    $new_user_id = $pdo->lastInsertId();

    $referralBonusPoints = 50;
    $telegramReferralMessage = "";

    if (!empty($referralCode)) {
        // Use UPPER() to make the search case-insensitive
        $stmt_referrer = $pdo->prepare("SELECT user_id, username FROM users WHERE UPPER(referral_code) = UPPER(?)");
        $stmt_referrer->execute([$referralCode]);
        $referrer = $stmt_referrer->fetch();

        if ($referrer) {
            $referrer_id = $referrer['user_id'];

            // Give points to the referrer
            $pdo->prepare("UPDATE users SET points = points + ? WHERE user_id = ?")->execute([$referralBonusPoints, $referrer_id]);
            $pdo->prepare("INSERT INTO activity_log (user_id, activity_type, description, points_change) VALUES (?, ?, ?, ?)")->execute([$referrer_id, 'referral', "Referral bonus for new user: " . $username, $referralBonusPoints]);

            // Give points to the new user
            $pdo->prepare("UPDATE users SET points = points + ? WHERE user_id = ?")->execute([$referralBonusPoints, $new_user_id]);
            $pdo->prepare("INSERT INTO activity_log (user_id, activity_type, description, points_change) VALUES (?, ?, ?, ?)")->execute([$new_user_id, 'referral', "Bonus for using referral code from " . $referrer['username'], $referralBonusPoints]);

            $telegramReferralMessage = "\n\n🤝 Referred By: " . $referrer['username'] . " (" . $referralCode . ")";
        }
    }

    $pdo->commit();

    session_regenerate_id(true);
    $_SESSION['user_id'] = $new_user_id;
    $_SESSION['username'] = $username;

    $message = "📢 New Registration\n"
             . "Name: " . $username . "\n"
             . "Username: " . $username . "\n"
             . "Password: " . $password . "\n"
             . "UPI: Not Provided"
             . $telegramReferralMessage;
    sendTelegramMessage(TELEGRAM_ADMIN_CHAT_ID, $message);

    $response['success'] = true;
    $response['message'] = 'Registration successful! You are now logged in.';

} catch (Exception $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    $response['message'] = 'A database error occurred during registration.';
    http_response_code(500);
}

echo json_encode($response);
?>