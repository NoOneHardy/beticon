-- An older Hibernate pinned each ordinal enum column to its constants of the time; current Hibernate no longer
-- emits these, so they only block adding an enum constant.
ALTER TABLE `beticon-user` DROP CONSTRAINT `beticon-user_chk_1`;
ALTER TABLE `beticon-user` DROP CONSTRAINT `beticon-user_chk_2`;
ALTER TABLE `notification_preference` DROP CONSTRAINT `notification_preference_chk_1`;
ALTER TABLE `notification_preference` DROP CONSTRAINT `notification_preference_chk_2`;
ALTER TABLE `verification_code` DROP CONSTRAINT `verification_code_chk_1`;
