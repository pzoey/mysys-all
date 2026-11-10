-- ODM 销售商品、订单需求与跟进引用/流程字段（MySQL 8）
-- 可重复执行。运行库 MySQL 8.0.32。
-- 第一阶段使用销售商品、订单需求及跟进引用列；wf_* 列先建好，第二阶段再接入办理。

-- ----------------------------
-- 字典：odm_unit（个 / 克 / 人时）
-- dict_type 使用 1761500 段；dict_data 使用 1761600 段中 0080-0082（避开已有 0001-0038 与菜单 0100+）
-- ----------------------------
INSERT INTO sys_dict_type
SELECT 1761500000000000200, 'ODM计量单位', 'odm_unit', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '销售商品销售单位与构成明细单位'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'odm_unit');

INSERT INTO sys_dict_data
SELECT 1761600000000000080, 1, '个', '个', 'odm_unit', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '计数单位'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_code = 1761600000000000080 OR (dict_type = 'odm_unit' AND dict_value = '个'));

INSERT INTO sys_dict_data
SELECT 1761600000000000081, 2, '克', '克', 'odm_unit', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '质量单位'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_code = 1761600000000000081 OR (dict_type = 'odm_unit' AND dict_value = '克'));

INSERT INTO sys_dict_data
SELECT 1761600000000000082, 3, '人时', '人时', 'odm_unit', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '工时单位'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_code = 1761600000000000082 OR (dict_type = 'odm_unit' AND dict_value = '人时'));

-- ----------------------------
-- 销售商品头
-- ----------------------------
CREATE TABLE IF NOT EXISTS odm_sales_product (
    product_id          bigint(20)      not null                   comment '销售商品ID',
    product_code        varchar(64)     not null                   comment '商品编号（服务端生成，版本间保持不变）',
    product_name        varchar(200)    not null                   comment '商品名称',
    task_id             bigint(20)      not null                   comment '所属线索任务ID → odm_task',
    project_id          bigint(20)      default null               comment '所属项目ID（冗余）→ odm_project',
    version_no          int(11)         not null default 1         comment '版本号（从1起，复制+1）',
    is_effective        char(1)         not null default '1'       comment '是否有效版本（1是 0否）',
    moq                 decimal(18,2)   not null                   comment '最小起订量（销售单位）',
    sales_unit          varchar(32)     not null                   comment '销售计量单位（字典 odm_unit）',
    compose_price       decimal(18,4)   default null               comment '构成价（明细小计之和，服务端汇总）',
    currency            varchar(16)     default null               comment '币种',
    source_product_id   bigint(20)      default null               comment '来源版本ID',
    remark              varchar(500)    default null               comment '备注',
    del_flag            char(1)         default '0'                comment '删除标志（0存在 1删除）',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    effective_task_id   bigint(20)      GENERATED ALWAYS AS (IF(is_effective = '1' AND del_flag = '0', task_id, NULL)) STORED comment '有效版本任务互斥键',
    primary key (product_id),
    unique key uk_odm_sales_product_effective_task (effective_task_id),
    key idx_odm_sales_product_task (task_id),
    key idx_odm_sales_product_code (product_code)
) engine=innodb comment='ODM销售商品（按线索任务版本化）';

-- ----------------------------
-- 销售商品构成明细
-- ----------------------------
CREATE TABLE IF NOT EXISTS odm_sales_product_line (
    line_id             bigint(20)      not null                   comment '明细ID',
    product_id          bigint(20)      not null                   comment '销售商品ID → odm_sales_product',
    line_no             int(11)         not null default 1         comment '行号',
    item_name           varchar(200)    not null                   comment '构成项名称',
    base_item_id        bigint(20)      default null               comment '可选引用基础物料 → base_item',
    quantity            decimal(18,6)   not null                   comment '每1个销售单位的用量',
    unit                varchar(32)     not null                   comment '构成计量单位（字典 odm_unit，与销售单位独立）',
    unit_price          decimal(18,4)   not null                   comment '构成单价',
    line_amount         decimal(18,4)   default null               comment '行金额（用量×单价，服务端计算）',
    remark              varchar(500)    default null               comment '备注',
    del_flag            char(1)         default '0'                comment '删除标志',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    primary key (line_id),
    key idx_odm_sales_product_line_product (product_id)
) engine=innodb comment='ODM销售商品构成明细（一层）';

-- ----------------------------
-- 销售商品阶梯售价
-- ----------------------------
CREATE TABLE IF NOT EXISTS odm_sales_product_tier (
    tier_id             bigint(20)      not null                   comment '档位ID',
    product_id          bigint(20)      not null                   comment '销售商品ID → odm_sales_product',
    qty_from            decimal(18,2)   not null                   comment '数量下限（含，销售单位）',
    qty_to              decimal(18,2)   default null               comment '数量上限（不含；空表示及以上）',
    unit_price          decimal(18,4)   not null                   comment '档位单价',
    remark              varchar(500)    default null               comment '备注',
    del_flag            char(1)         default '0'                comment '删除标志',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    primary key (tier_id),
    key idx_odm_sales_product_tier_product (product_id)
) engine=innodb comment='ODM销售商品阶梯售价（左闭右开）';

-- ----------------------------
-- 订单需求头
-- ----------------------------
CREATE TABLE IF NOT EXISTS odm_order_demand (
    demand_id              bigint(20)      not null                   comment '订单需求ID',
    demand_code            varchar(64)     not null                   comment '需求编号（服务端生成）',
    task_id                bigint(20)      not null                   comment '所属线索任务ID → odm_task',
    project_id             bigint(20)      default null               comment '所属项目ID（冗余）→ odm_project',
    po_num                 varchar(64)     default null               comment '客户PO号',
    order_date             date            default null               comment '下单日期',
    request_delivery_date  date            default null               comment '要求交付日期',
    total_qty              decimal(18,2)   default null               comment '订单数量合计（服务端汇总，销售单位）',
    total_amount           decimal(18,2)   default null               comment '订单金额合计（服务端汇总）',
    currency               varchar(16)     default null               comment '币种（必须与所引商品版本一致）',
    remark                 varchar(500)    default null               comment '备注',
    del_flag               char(1)         default '0'                comment '删除标志',
    create_dept            bigint(20)      default null               comment '创建部门',
    create_by              bigint(20)      default null               comment '创建者',
    create_time            datetime                                   comment '创建时间',
    update_by              bigint(20)      default null               comment '更新者',
    update_time            datetime                                   comment '更新时间',
    primary key (demand_id),
    unique key uk_odm_order_demand_code (demand_code),
    key idx_odm_order_demand_task (task_id),
    key idx_odm_order_demand_po (po_num)
) engine=innodb comment='ODM订单需求';

-- ----------------------------
-- 订单需求行（钉住商品版本并快照档价）
-- ----------------------------
CREATE TABLE IF NOT EXISTS odm_order_demand_line (
    line_id             bigint(20)      not null                   comment '行ID',
    demand_id           bigint(20)      not null                   comment '订单需求ID → odm_order_demand',
    line_no             int(11)         not null default 1         comment '行号',
    product_id          bigint(20)      not null                   comment '销售商品版本ID → odm_sales_product.product_id',
    product_version_no  int(11)         not null                   comment '下单时的商品版本号（落库后不可改）',
    order_qty           decimal(18,2)   not null                   comment '下单数量（销售单位）',
    unit                varchar(32)     default null               comment '销售单位（来自商品 sales_unit 快照）',
    tier_qty_from       decimal(18,2)   default null               comment '命中档位数量下限快照',
    tier_qty_to         decimal(18,2)   default null               comment '命中档位数量上限快照（空表示及以上）',
    tier_unit_price     decimal(18,4)   default null               comment '命中档位单价快照',
    line_amount         decimal(18,2)   default null               comment '行金额（数量×档位单价，服务端计算）',
    remark              varchar(500)    default null               comment '备注',
    del_flag            char(1)         default '0'                comment '删除标志',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    primary key (line_id),
    key idx_odm_order_demand_line_demand (demand_id),
    key idx_odm_order_demand_line_product (product_id)
) engine=innodb comment='ODM订单需求行（钉住商品版本并快照档价）';

-- ----------------------------
-- 跟进：引用列 + 流程列（流程列第二阶段使用）
-- ----------------------------
SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'sales_product_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `sales_product_id` bigint(20) default null comment ''报价跟进引用的销售商品版本ID''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;

SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'order_demand_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `order_demand_id` bigint(20) default null comment ''类型4跟进引用的订单需求ID''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;

SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'wf_instance_id');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `wf_instance_id` bigint(20) default null comment ''Warm-Flow流程实例ID''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;

SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'wf_flow_code');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `wf_flow_code` varchar(64) default null comment ''流程定义编码''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;

SET @__c := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND COLUMN_NAME = 'wf_status');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD COLUMN `wf_status` varchar(32) default null comment ''流程状态（同 BusinessStatusEnum）''',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;

SET @__c := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND INDEX_NAME = 'idx_odm_follow_sales_product');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD KEY `idx_odm_follow_sales_product` (`sales_product_id`)',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;

SET @__c := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'odm_task_follow' AND INDEX_NAME = 'idx_odm_follow_order_demand');
SET @__s := IF(@__c = 0,
  'ALTER TABLE `odm_task_follow` ADD KEY `idx_odm_follow_order_demand` (`order_demand_id`)',
  'SELECT 1');
PREPARE __stmt FROM @__s; EXECUTE __stmt; DEALLOCATE PREPARE __stmt;
