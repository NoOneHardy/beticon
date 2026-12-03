-- MySQL can only rename a foreign key by dropping and re-adding it, and H2 cannot rename an index,
-- so every key is rebuilt.
ALTER TABLE `bet` DROP FOREIGN KEY `FKjq6vn7gp8cc4rrle8t0vxgdrd`;
ALTER TABLE `bet` DROP FOREIGN KEY `FKl1as9g4a4n5j4l6csb664hqrl`;
ALTER TABLE `game` DROP FOREIGN KEY `FK2afmo9x5nx9fufo63s04pjhjp`;
ALTER TABLE `game` DROP FOREIGN KEY `FK6ifx03pkqlrpuickivf79w2rf`;
ALTER TABLE `game` DROP FOREIGN KEY `FKec93uhpddmlnvxj2ofyjl5f0n`;
ALTER TABLE `game` DROP FOREIGN KEY `FKp1wayktvdpqk4opd0wo9f9n00`;
ALTER TABLE `notification` DROP FOREIGN KEY `FKgktgu2niusxvqaspsi9qobs4c`;
ALTER TABLE `score` DROP FOREIGN KEY `FK7kisjkdga5kr3mk2kwcxhkpi7`;
ALTER TABLE `verification_code` DROP FOREIGN KEY `FKe80w6ic3fo2xlmlsufsw2cm9p`;
ALTER TABLE `bet_points` DROP FOREIGN KEY `FK_bet_points_bet`;
ALTER TABLE `user_points` DROP FOREIGN KEY `FK_user_points_user`;
ALTER TABLE `preference` DROP FOREIGN KEY `FK_preference_user`;

ALTER TABLE `bet` DROP INDEX `FKjq6vn7gp8cc4rrle8t0vxgdrd`;
ALTER TABLE `bet` DROP INDEX `FKl1as9g4a4n5j4l6csb664hqrl`;
ALTER TABLE `game` DROP INDEX `FK2afmo9x5nx9fufo63s04pjhjp`;
ALTER TABLE `game` DROP INDEX `FK6ifx03pkqlrpuickivf79w2rf`;
ALTER TABLE `game` DROP INDEX `FKec93uhpddmlnvxj2ofyjl5f0n`;
ALTER TABLE `game` DROP INDEX `UKoli8fqjob9wjidurq4sxp1q9g`;
ALTER TABLE `notification` DROP INDEX `FKgktgu2niusxvqaspsi9qobs4c`;
ALTER TABLE `score` DROP INDEX `UKdhqfr6q6rwr4xbe6iu0n1cj88`;
ALTER TABLE `verification_code` DROP INDEX `FKe80w6ic3fo2xlmlsufsw2cm9p`;

CREATE INDEX `fk_bet_user_id` ON `bet` (`user_id`);
CREATE INDEX `fk_bet_game_id` ON `bet` (`game_id`);
CREATE INDEX `fk_game_group_id` ON `game` (`group_id`);
CREATE INDEX `fk_game_team_guest_id` ON `game` (`team_guest_id`);
CREATE INDEX `fk_game_team_home_id` ON `game` (`team_home_id`);
CREATE UNIQUE INDEX `uk_game_result_id` ON `game` (`result_id`);
CREATE INDEX `fk_notification_user_id` ON `notification` (`user_id`);
CREATE UNIQUE INDEX `uk_score_game_id` ON `score` (`game_id`);
CREATE INDEX `fk_verification_code_user_id` ON `verification_code` (`user_id`);
CREATE INDEX `fk_preference_user_id` ON `preference` (`user_id`);

ALTER TABLE `bet` ADD CONSTRAINT `fk_bet_user_id` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`);
ALTER TABLE `bet` ADD CONSTRAINT `fk_bet_game_id` FOREIGN KEY (`game_id`) REFERENCES `game` (`id`);
ALTER TABLE `game` ADD CONSTRAINT `fk_game_group_id` FOREIGN KEY (`group_id`) REFERENCES `beticon-group` (`id`);
ALTER TABLE `game` ADD CONSTRAINT `fk_game_team_guest_id` FOREIGN KEY (`team_guest_id`) REFERENCES `team` (`id`);
ALTER TABLE `game` ADD CONSTRAINT `fk_game_team_home_id` FOREIGN KEY (`team_home_id`) REFERENCES `team` (`id`);
ALTER TABLE `game` ADD CONSTRAINT `fk_game_result_id` FOREIGN KEY (`result_id`) REFERENCES `score` (`id`);
ALTER TABLE `notification` ADD CONSTRAINT `fk_notification_user_id` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`);
ALTER TABLE `score` ADD CONSTRAINT `fk_score_game_id` FOREIGN KEY (`game_id`) REFERENCES `game` (`id`);
ALTER TABLE `verification_code` ADD CONSTRAINT `fk_verification_code_user_id` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`);
ALTER TABLE `bet_points` ADD CONSTRAINT `fk_bet_points_bet_id` FOREIGN KEY (`bet_id`) REFERENCES `bet` (`id`) ON DELETE CASCADE;
ALTER TABLE `user_points` ADD CONSTRAINT `fk_user_points_user_id` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`) ON DELETE CASCADE;
ALTER TABLE `preference` ADD CONSTRAINT `fk_preference_user_id` FOREIGN KEY (`user_id`) REFERENCES `beticon-user` (`id`);
