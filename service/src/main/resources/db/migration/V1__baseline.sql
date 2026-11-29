CREATE TABLE `bet` (
  `id` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `joker` int NOT NULL,
  `points` int DEFAULT NULL,
  `score_team_guest` int DEFAULT NULL,
  `score_team_home` int DEFAULT NULL,
  `game_id` varchar(255) NOT NULL,
  `user_id` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKl1as9g4a4n5j4l6csb664hqrl` (`game_id`),
  KEY `FKjq6vn7gp8cc4rrle8t0vxgdrd` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `beticon-group` (
  `id` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `is_knockout` bit(1) NOT NULL,
  `name` varchar(255) NOT NULL,
  `sort-order` int NOT NULL,
  `thumbnail` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `beticon-user` (
  `id` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `application_reviewed_at` datetime(6) DEFAULT NULL,
  `avatar_url` varchar(255) DEFAULT NULL,
  `email` varchar(255) NOT NULL,
  `email_verified_at` datetime(6) DEFAULT NULL,
  `firstname` varchar(255) NOT NULL,
  `last_reviewed_points` int DEFAULT NULL,
  `lastname` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `points` int NOT NULL,
  `role` tinyint NOT NULL,
  `user_application_status` tinyint DEFAULT NULL,
  `username` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `beticon-user_chk_1` CHECK ((`role` between 0 and 1)),
  CONSTRAINT `beticon-user_chk_2` CHECK ((`user_application_status` between 0 and 2))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `game` (
  `id` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `timestamp` datetime(6) NOT NULL,
  `group_id` varchar(255) NOT NULL,
  `result_id` varchar(255) DEFAULT NULL,
  `team_guest_id` varchar(255) NOT NULL,
  `team_home_id` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKoli8fqjob9wjidurq4sxp1q9g` (`result_id`),
  KEY `FK2afmo9x5nx9fufo63s04pjhjp` (`group_id`),
  KEY `FK6ifx03pkqlrpuickivf79w2rf` (`team_guest_id`),
  KEY `FKec93uhpddmlnvxj2ofyjl5f0n` (`team_home_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `notification` (
  `id` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `content` varchar(255) DEFAULT NULL,
  `is_read` bit(1) DEFAULT NULL,
  `route` varchar(255) DEFAULT NULL,
  `title` varchar(255) DEFAULT NULL,
  `type` enum('APPROVAL','NEW_GAME','NEW_RESULT','RANKING_UPDATE','REJECTION','REMINDER') DEFAULT NULL,
  `user_id` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKgktgu2niusxvqaspsi9qobs4c` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `notification_preference` (
  `id` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `channel` tinyint DEFAULT NULL,
  `selected` bit(1) NOT NULL,
  `type` tinyint DEFAULT NULL,
  `user_id` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK490ntru11rk5ear3f4ymvtdd3` (`user_id`),
  CONSTRAINT `notification_preference_chk_1` CHECK ((`channel` between 0 and 1)),
  CONSTRAINT `notification_preference_chk_2` CHECK ((`type` between 0 and 5))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `score` (
  `id` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `score_team_guest` int NOT NULL,
  `score_team_home` int NOT NULL,
  `game_id` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKdhqfr6q6rwr4xbe6iu0n1cj88` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `team` (
  `id` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `flag` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `short_name` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `verification_code` (
  `id` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `code` varchar(255) DEFAULT NULL,
  `expires_at` datetime(6) DEFAULT NULL,
  `type` tinyint DEFAULT NULL,
  `user_id` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKe80w6ic3fo2xlmlsufsw2cm9p` (`user_id`),
  CONSTRAINT `verification_code_chk_1` CHECK ((`type` between 0 and 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE `bet` ADD CONSTRAINT `FKjq6vn7gp8cc4rrle8t0vxgdrd` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`);
ALTER TABLE `bet` ADD CONSTRAINT `FKl1as9g4a4n5j4l6csb664hqrl` FOREIGN KEY (`game_id`) REFERENCES `game` (`id`);
ALTER TABLE `game` ADD CONSTRAINT `FK2afmo9x5nx9fufo63s04pjhjp` FOREIGN KEY (`group_id`) REFERENCES `beticon-group` (`id`);
ALTER TABLE `game` ADD CONSTRAINT `FK6ifx03pkqlrpuickivf79w2rf` FOREIGN KEY (`team_guest_id`) REFERENCES `team` (`id`);
ALTER TABLE `game` ADD CONSTRAINT `FKec93uhpddmlnvxj2ofyjl5f0n` FOREIGN KEY (`team_home_id`) REFERENCES `team` (`id`);
ALTER TABLE `game` ADD CONSTRAINT `FKp1wayktvdpqk4opd0wo9f9n00` FOREIGN KEY (`result_id`) REFERENCES `score` (`id`);
ALTER TABLE `notification` ADD CONSTRAINT `FKgktgu2niusxvqaspsi9qobs4c` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`);
ALTER TABLE `notification_preference` ADD CONSTRAINT `FK490ntru11rk5ear3f4ymvtdd3` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`);
ALTER TABLE `score` ADD CONSTRAINT `FK7kisjkdga5kr3mk2kwcxhkpi7` FOREIGN KEY (`game_id`) REFERENCES `game` (`id`);
ALTER TABLE `verification_code` ADD CONSTRAINT `FKe80w6ic3fo2xlmlsufsw2cm9p` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`);
