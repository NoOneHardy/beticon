INSERT INTO `preference` (`user_id`, `preference_key`, `preference_value`)
SELECT
  `user_id`,
  CASE `channel`
    WHEN 0 THEN CASE `type`
      WHEN 0 THEN 'notifications.IN_APP.REMINDER'
      WHEN 1 THEN 'notifications.IN_APP.NEW_GAME'
      WHEN 2 THEN 'notifications.IN_APP.NEW_RESULT'
      WHEN 3 THEN 'notifications.IN_APP.APPROVAL'
      WHEN 4 THEN 'notifications.IN_APP.REJECTION'
      WHEN 5 THEN 'notifications.IN_APP.RANKING_UPDATE'
    END
    WHEN 1 THEN CASE `type`
      WHEN 0 THEN 'notifications.EMAIL.REMINDER'
      WHEN 1 THEN 'notifications.EMAIL.NEW_GAME'
      WHEN 2 THEN 'notifications.EMAIL.NEW_RESULT'
      WHEN 3 THEN 'notifications.EMAIL.APPROVAL'
      WHEN 4 THEN 'notifications.EMAIL.REJECTION'
      WHEN 5 THEN 'notifications.EMAIL.RANKING_UPDATE'
    END
  END,
  -- Nothing kept these rows unique, and one opt-out among them is enough.
  CASE WHEN MAX(CASE WHEN `selected` THEN 0 ELSE 1 END) = 1 THEN 'false' ELSE 'true' END
FROM `notification_preference`
WHERE `user_id` IS NOT NULL AND `channel` IS NOT NULL AND `type` IS NOT NULL
GROUP BY `user_id`, `channel`, `type`;

DROP TABLE `notification_preference`;
