-- D19: MySQL 8; 依赖既有 ODM/OSS/用户表。仅编写，未执行。
-- 可重复执行 CREATE IF NOT EXISTS；不修复既有错误结构。先备份，再按文档验证；DDL 不可事务回滚。
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS odm_customer_contact (
  contact_id bigint NOT NULL,
  customer_id bigint NOT NULL,
  contact_name varchar(100) NOT NULL,
  email varchar(254) NULL,
  phone varchar(50) NULL,
  position varchar(100) NULL,
  status varchar(16) NOT NULL DEFAULT 'ACTIVE',
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (contact_id),
  KEY ix_contact_customer (customer_id,status),
  KEY ix_contact_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_message_account (
  account_id bigint NOT NULL,
  account_name varchar(100) NOT NULL,
  channel varchar(20) NOT NULL DEFAULT 'EMAIL',
  host varchar(255) NOT NULL,
  port int NOT NULL DEFAULT 993,
  username varchar(254) NOT NULL,
  credential_ref varchar(100) NOT NULL,
  folder_name varchar(255) NOT NULL DEFAULT 'INBOX',
  owner_user_id bigint NOT NULL,
  owner_dept_id bigint NULL,
  enabled tinyint NOT NULL DEFAULT 0,
  `cursor` varchar(100) NULL,
  uid_validity varchar(100) NULL,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_message_thread (
  thread_id bigint NOT NULL,
  account_id bigint NOT NULL,
  thread_key varchar(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  subject varchar(500) NULL,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (thread_id),
  UNIQUE KEY uk_thread (account_id,thread_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_customer_message (
  message_id bigint NOT NULL,
  account_id bigint NOT NULL,
  thread_id bigint NOT NULL,
  external_id varchar(255) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  rfc_message_id varchar(998) NULL,
  in_reply_to varchar(998) NULL,
  references_text text NULL,
  channel varchar(20) NOT NULL,
  sender varchar(500) NULL,
  subject varchar(500) NULL,
  body_text longtext NULL,
  body_html longtext NULL,
  raw_oss_id bigint NULL,
  received_at datetime NOT NULL,
  status varchar(20) NOT NULL DEFAULT 'NEW',
  customer_id bigint NULL,
  assignee_id bigint NOT NULL,
  raw_content longtext NOT NULL,
  content_hash varchar(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  origin_task_id bigint NULL,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (message_id),
  UNIQUE KEY uk_message_external (account_id,external_id),
  UNIQUE KEY uk_message_content (account_id,content_hash),
  KEY ix_message_thread (thread_id,received_at,message_id),
  KEY ix_message_inbox (assignee_id,status,received_at),
  KEY ix_message_customer (customer_id,received_at),
  KEY ix_message_received (received_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_message_attachment (
  attachment_id bigint NOT NULL,
  message_id bigint NOT NULL,
  oss_id bigint NOT NULL,
  content_type varchar(255) NULL,
  file_size bigint NOT NULL,
  content_id varchar(998) NULL,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (attachment_id),
  UNIQUE KEY uk_attachment (message_id,oss_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_message_participant (
  participant_id bigint NOT NULL,
  message_id bigint NOT NULL,
  participant_role varchar(10) NOT NULL,
  address varchar(254) NOT NULL,
  display_name varchar(255) NULL,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (participant_id),
  KEY ix_participant_message (message_id,participant_role),
  KEY ix_participant_address (address)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_message_relation (
  relation_id bigint NOT NULL,
  source_type varchar(20) NOT NULL,
  source_id bigint NOT NULL,
  object_type varchar(20) NOT NULL,
  object_id bigint NOT NULL,
  analysis_id bigint NULL,
  active tinyint NOT NULL DEFAULT 1,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (relation_id),
  UNIQUE KEY uk_relation (source_type,source_id,object_type,object_id),
  KEY ix_relation_object (object_type,object_id,source_type,active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_customer_communication (
  communication_id bigint NOT NULL,
  communication_code varchar(64) NOT NULL,
  request_key varchar(100) NOT NULL,
  request_hash varchar(64) NOT NULL,
  customer_id bigint NOT NULL,
  contact_id bigint NULL,
  communication_type varchar(20) NOT NULL,
  direction varchar(16) NOT NULL,
  occurred_at datetime NOT NULL,
  subject varchar(500) NOT NULL,
  content longtext NOT NULL,
  participant_user_ids varchar(2000) NULL,
  next_plan text NULL,
  next_at datetime NULL,
  next_owner_id bigint NULL,
  approval_id varchar(150) NULL,
  approval_source varchar(100) NULL,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (communication_id),
  UNIQUE KEY uk_communication_request (create_by,request_key),
  UNIQUE KEY uk_communication_code (communication_code),
  KEY ix_communication_customer (customer_id,occurred_at,communication_id),
  KEY ix_communication_contact (contact_id,occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_communication_message (
  id bigint NOT NULL,
  communication_id bigint NOT NULL,
  message_id bigint NOT NULL,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_communication_message (communication_id,message_id),
  KEY ix_cm_message (message_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_message_analysis (
  analysis_id bigint NOT NULL,
  request_hash varchar(64) NULL,
  message_id bigint NOT NULL,
  summary text NULL,
  extracted_requirements longtext NULL,
  suggested_relations longtext NULL,
  confidence decimal(5,4) NULL,
  state varchar(20) NOT NULL DEFAULT 'SUGGESTED',
  approval_source varchar(100) NULL,
  approval_id varchar(150) NULL,
  approval_hash varchar(64) NULL,
  confirmed_summary text NULL,
  confirmed_requirements longtext NULL,
  confirmed_by bigint NULL,
  confirmed_ding_user_id varchar(100) NULL,
  confirmed_at datetime NULL,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (analysis_id),
  KEY ix_analysis_message (message_id,analysis_id),
  UNIQUE KEY uk_analysis_request (message_id,create_by,request_hash),
  UNIQUE KEY uk_analysis_approval (approval_source,approval_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_message_processing (
  processing_id bigint NOT NULL,
  message_id bigint NOT NULL,
  action varchar(40) NOT NULL,
  operator_id bigint NOT NULL,
  ding_user_id varchar(100) NULL,
  detail longtext NULL,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (processing_id),
  KEY ix_processing_message (message_id,processing_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS odm_message_sync (
  sync_id bigint NOT NULL,
  account_id bigint NOT NULL,
  started_at datetime NOT NULL,
  finished_at datetime NULL,
  sync_status varchar(20) NOT NULL,
  received_count int NOT NULL DEFAULT 0,
  duplicate_count int NOT NULL DEFAULT 0,
  failed_count int NOT NULL DEFAULT 0,
  cursor_before varchar(100) NULL,
  cursor_after varchar(100) NULL,
  error_code varchar(50) NULL,
  create_dept bigint NULL,
  create_by bigint NULL,
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by bigint NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (sync_id),
  KEY ix_sync_account (account_id,started_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
