<?php
// telegram_helper.php

// --- Telegram Bot Configuration ---
// WARNING: Do not share your Bot Token publicly.
define('TELEGRAM_BOT_TOKEN', '8406811148:AAFOYqV_6Doi85DrNhsevnNDE6A9jqMnBHI');
define('TELEGRAM_ADMIN_CHAT_ID', '7913590107');

/**
 * Sends a message to a specific Telegram chat.
 *
 * @param string $chatId The chat ID to send the message to.
 * @param string $message The message text.
 * @return bool True on success, false on failure.
 */
function sendTelegramMessage($chatId, $message) {
    // URL encode the message text
    $encodedMessage = urlencode($message);

    // Construct the Telegram API URL
    $url = "https://api.telegram.org/bot" . TELEGRAM_BOT_TOKEN . "/sendMessage?chat_id=" . $chatId . "&text=" . $encodedMessage;

    // Use cURL to send the request
    $ch = curl_init();
    curl_setopt($ch, CURLOPT_URL, $url);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    $result = curl_exec($ch);
    $http_code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    // Check for success (HTTP 200 OK)
    if ($http_code == 200 && $result) {
        $response_data = json_decode($result, true);
        return $response_data['ok'];
    }

    return false;
}
?>