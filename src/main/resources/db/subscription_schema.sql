-- Subscription-based application tables for GMS
-- Run this script in MySQL database `gms` before starting the backend (ddl-auto=validate).

CREATE TABLE IF NOT EXISTS `mst_subscription_plans` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `plan_code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `plan_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `duration_months` int NOT NULL,
  `price` decimal(10,2) NOT NULL,
  `currency` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'INR',
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_popular` tinyint(1) NOT NULL DEFAULT '0',
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_subscription_plan_code` (`plan_code`),
  CONSTRAINT `chk_sub_plan_duration` CHECK ((`duration_months` > 0)),
  CONSTRAINT `chk_sub_plan_price` CHECK ((`price` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `tbl_gym_subscriptions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `subscription_token` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `plan_id` bigint NOT NULL,
  `gym_id` bigint DEFAULT NULL,
  `created_by_user_id` bigint DEFAULT NULL,
  `amount_paid` decimal(10,2) NOT NULL DEFAULT '0.00',
  `payment_method` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `payment_reference` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_bypass` tinyint(1) NOT NULL DEFAULT '0',
  `token_used` tinyint(1) NOT NULL DEFAULT '0',
  `token_expires_at` timestamp NULL DEFAULT NULL,
  `start_date` date DEFAULT NULL,
  `end_date` date DEFAULT NULL,
  `status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING_SIGNUP',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_gym_sub_token` (`subscription_token`),
  KEY `idx_gym_sub_plan` (`plan_id`),
  KEY `idx_gym_sub_gym` (`gym_id`),
  KEY `idx_gym_sub_user` (`created_by_user_id`),
  CONSTRAINT `fk_gym_sub_plan` FOREIGN KEY (`plan_id`) REFERENCES `mst_subscription_plans` (`id`),
  CONSTRAINT `fk_gym_sub_gym` FOREIGN KEY (`gym_id`) REFERENCES `mst_gym` (`id`),
  CONSTRAINT `fk_gym_sub_user` FOREIGN KEY (`created_by_user_id`) REFERENCES `tbl_users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed default subscription plans (idempotent)
INSERT INTO `mst_subscription_plans` (`plan_code`, `plan_name`, `duration_months`, `price`, `currency`, `description`, `is_popular`, `is_active`)
VALUES
  ('PLAN_1M', '1 Month', 1, 999.00, 'INR', 'Full gym management access for 1 month', 0, 1),
  ('PLAN_3M', '3 Months', 3, 2499.00, 'INR', 'Save ₹498 compared to monthly billing', 1, 1),
  ('PLAN_1Y', '1 Year', 12, 8999.00, 'INR', 'Best value — save ₹2,989 every year', 0, 1)
ON DUPLICATE KEY UPDATE
  `plan_name` = VALUES(`plan_name`),
  `duration_months` = VALUES(`duration_months`),
  `price` = VALUES(`price`),
  `description` = VALUES(`description`),
  `is_popular` = VALUES(`is_popular`),
  `is_active` = VALUES(`is_active`);
