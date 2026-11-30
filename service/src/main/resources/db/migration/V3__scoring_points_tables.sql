-- The cascades keep Bets and users removable: their points used to be columns of the row and went with it.
CREATE TABLE `bet_points` (
  `bet_id` varchar(255) NOT NULL,
  `user_id` varchar(255) NOT NULL,
  `points` int DEFAULT NULL,
  PRIMARY KEY (`bet_id`),
  KEY `FK_bet_points_user` (`user_id`),
  CONSTRAINT `FK_bet_points_bet` FOREIGN KEY (`bet_id`) REFERENCES `bet` (`id`) ON DELETE CASCADE,
  CONSTRAINT `FK_bet_points_user` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `user_points` (
  `user_id` varchar(255) NOT NULL,
  `total` int NOT NULL,
  `last_reviewed` int DEFAULT NULL,
  PRIMARY KEY (`user_id`),
  CONSTRAINT `FK_user_points_user` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO `bet_points` (`bet_id`, `user_id`, `points`)
SELECT `id`, `user_id`, `points` FROM `bet` WHERE `points` IS NOT NULL;

INSERT INTO `user_points` (`user_id`, `total`, `last_reviewed`)
SELECT `id`, `points`, `last_reviewed_points` FROM `beticon-user`;

ALTER TABLE `bet` DROP COLUMN `points`;
ALTER TABLE `beticon-user` DROP COLUMN `points`;
ALTER TABLE `beticon-user` DROP COLUMN `last_reviewed_points`;
