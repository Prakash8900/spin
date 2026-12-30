CREATE TABLE `withdrawals` (
  `withdrawal_id` int(11) NOT NULL AUTO_INCREMENT,
  `user_id` int(11) NOT NULL,
  `amount_points` bigint(20) NOT NULL,
  `method` varchar(50) NOT NULL,
  `details` varchar(255) NOT NULL,
  `status` enum('pending','approved','rejected') NOT NULL DEFAULT 'pending',
  `request_timestamp` timestamp NOT NULL DEFAULT current_timestamp(),
  `processed_timestamp` timestamp NULL DEFAULT NULL,
  `admin_notes` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`withdrawal_id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `withdrawals_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;