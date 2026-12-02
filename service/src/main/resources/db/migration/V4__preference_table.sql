CREATE TABLE `preference` (
  `user_id` varchar(255) NOT NULL,
  `preference_key` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
  `preference_value` varchar(255) NOT NULL,
  PRIMARY KEY (`user_id`, `preference_key`),
  CONSTRAINT `FK_preference_user` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
