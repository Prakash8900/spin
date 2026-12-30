<?php
session_start();
header('Content-Type: application/json');

require 'db_connect.php';
require 'telegram_helper.php';

// Ensure user is logged in
$current_user_id = require_login();

$response = ['success' => false, 'message' => ''];
$input = json_decode(file_get_contents('php://input'), true);

$subject = trim($input['subject'] ?? '');
$message = trim($input['message'] ?? '');

if (empty($subject) || empty($message)) {
    $response['message'] = 'Subject and message cannot be empty.';
    echo json_encode($response);
    exit;
}

try {
    $pdo->beginTransaction();

    // 1. Get user details
    $stmt_user = $pdo->prepare("SELECT username FROM users WHERE user_id = ?");
    $stmt_user->execute([$current_user_id]);
    $user = $stmt_user->fetch();

    if (!$user) {
        throw new Exception("User not found.");
    }

    // 2. Save the ticket to the database
    $stmt_ticket = $pdo->prepare("INSERT INTO support_tickets (user_id, subject, message) VALUES (?, ?, ?)");
    $stmt_ticket->execute([$current_user_id, $subject, $message]);

    // 3. Format and send the message to your Telegram
    $telegram_message = "📧 New Support Message!\n\n"
                      . "👤 User: " . $user['username'] . " (ID: " . $current_user_id . ")\n"
                      . "ር Subject: " . $subject . "\n\n"
                      . "📝 Message:\n" . $message;

    sendTelegramMessage(TELEGRAM_ADMIN_CHAT_ID, $telegram_message);

    $pdo->commit();

    $response['success'] = true;
    $response['message'] = 'Your message has been sent successfully! We will get back to you shortly.';

} catch (Exception $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    $response['message'] = 'An error occurred while sending your message.';
    http_response_code(500);
}

echo json_encode($response);
?>