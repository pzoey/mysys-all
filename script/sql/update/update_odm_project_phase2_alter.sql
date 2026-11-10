-- ODM V1 业务表扩列（幂等）
-- 列注释省略以避免动态 SQL 引号问题；语义见 V1.2 方案文档
-- sales_to_country 保留不删；pause_* 供有效逾期计算

SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_project' AND COLUMN_NAME = 'customer_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_project` ADD COLUMN `customer_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_project' AND COLUMN_NAME = 'brand_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_project` ADD COLUMN `brand_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_project' AND COLUMN_NAME = 'sales_country_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_project` ADD COLUMN `sales_country_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_project' AND COLUMN_NAME = 'sales_country_name');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_project` ADD COLUMN `sales_country_name` varchar(100) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_project' AND COLUMN_NAME = 'pause_at');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_project` ADD COLUMN `pause_at` datetime default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_project' AND COLUMN_NAME = 'pause_days_accum');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_project` ADD COLUMN `pause_days_accum` int(11) default 0',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'customer_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `customer_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'brand_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `brand_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'customer_name');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `customer_name` varchar(200) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'brand_name');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `brand_name` varchar(200) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'project_code');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `project_code` varchar(64) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'project_name');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `project_name` varchar(200) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'manage_status');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `manage_status` char(1) default ''1''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'initiator_user_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `initiator_user_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'accept_user_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `accept_user_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'plan_start_date');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `plan_start_date` date default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'plan_end_date');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `plan_end_date` date default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'actual_start_date');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `actual_start_date` date default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'actual_end_date');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `actual_end_date` date default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'pause_at');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `pause_at` datetime default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'pause_days_accum');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `pause_days_accum` int(11) default 0',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'cust_design_confirm');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `cust_design_confirm` char(1) default ''2''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'cust_sample_confirm');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `cust_sample_confirm` char(1) default ''2''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'cust_price_confirm');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `cust_price_confirm` char(1) default ''2''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND COLUMN_NAME = 'cust_delivery_confirm');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD COLUMN `cust_delivery_confirm` char(1) default ''2''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'customer_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `customer_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'customer_name');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `customer_name` varchar(200) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'task_code');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `task_code` varchar(64) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'task_name');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `task_name` varchar(200) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'project_code');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `project_code` varchar(64) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'initiator_user_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `initiator_user_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'owner_user_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `owner_user_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'accept_user_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `accept_user_id` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'plan_start_date');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `plan_start_date` date default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'actual_start_date');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `actual_start_date` date default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'accept_time');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `accept_time` datetime default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'accept_result');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `accept_result` char(1) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'reject_note');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `reject_note` varchar(2000) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'customer_confirm');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `customer_confirm` char(1) default ''2''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'real_cost');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `real_cost` decimal(18,4) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'act_cost');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `act_cost` decimal(18,4) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'target_gross_rate');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `target_gross_rate` decimal(8,4) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'request_delivery_date');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `request_delivery_date` date default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'advance_flag');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `advance_flag` char(1) default ''N''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'advance_reason');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `advance_reason` varchar(500) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'advance_by');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `advance_by` bigint(20) default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'pause_at');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `pause_at` datetime default null',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'pause_days_accum');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `pause_days_accum` int(11) default 0',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_project' AND INDEX_NAME = 'idx_odm_project_customer');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_project` ADD INDEX `idx_odm_project_customer` (`customer_id`)',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_project' AND INDEX_NAME = 'idx_odm_project_brand');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_project` ADD INDEX `idx_odm_project_brand` (`brand_id`)',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_project' AND INDEX_NAME = 'idx_odm_project_sales_country');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_project` ADD INDEX `idx_odm_project_sales_country` (`sales_country_id`)',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND INDEX_NAME = 'idx_odm_task_customer');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD INDEX `idx_odm_task_customer` (`customer_id`)',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task' AND INDEX_NAME = 'idx_odm_task_manage');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task` ADD INDEX `idx_odm_task_manage` (`manage_status`)',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;


SET @__c := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND INDEX_NAME = 'idx_odm_follow_customer');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD INDEX `idx_odm_follow_customer` (`customer_id`)',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;
