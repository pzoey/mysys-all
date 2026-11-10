-- 执行务必：mysql --default-character-set=utf8mb4 ...
SET NAMES utf8mb4;

-- ODM V1 主数据表：国家 / 客户 / 品牌（MySQL，幂等）
-- 依据：docs/odm-项目管理完善方案-V1.2.md §3.1–3.3

CREATE TABLE IF NOT EXISTS odm_country (
    country_id       bigint(20)      not null                   comment '国家ID',
    country_code     varchar(16)     not null                   comment '国家编码（ISO优先）',
    country_name     varchar(100)    not null                   comment '中文名',
    country_name_en  varchar(100)    default null               comment '英文名',
    phone_code       varchar(16)     default null               comment '电话区号',
    order_num        int(4)          default 0                  comment '排序',
    status           char(1)         default '0'                comment '状态（0正常 1停用）',
    remark           varchar(500)    default null               comment '备注',
    del_flag         char(1)         default '0'                comment '删除标志',
    create_dept      bigint(20)      default null               comment '创建部门',
    create_by        bigint(20)      default null               comment '创建者',
    create_time      datetime                                   comment '创建时间',
    update_by        bigint(20)      default null               comment '更新者',
    update_time      datetime                                   comment '更新时间',
    primary key (country_id),
    unique key uk_odm_country_code (country_code)
) engine=innodb comment='ODM国家主数据';

CREATE TABLE IF NOT EXISTS odm_customer (
    customer_id         bigint(20)      not null                   comment '客户ID',
    customer_code       varchar(64)     not null                   comment '客户代码',
    customer_name       varchar(200)    not null                   comment '客户全称',
    customer_level      char(1)         default null               comment '客户级别（字典）',
    customer_status     char(1)         default null               comment '客户状态（字典）',
    parent_customer_id  bigint(20)      default null               comment '上级客户',
    owner_user_id       bigint(20)      default null               comment '负责人 → sys_user',
    phone               varchar(64)     default null               comment '电话',
    address             varchar(500)    default null               comment '地址',
    region              char(1)         default null               comment '区域（字典）',
    currency            varchar(16)     default null               comment '默认币种',
    country_id          bigint(20)      default null               comment '注册/主体国家 → odm_country',
    country_name        varchar(100)    default null               comment '注册国名称快照',
    status              char(1)         default '0'                comment '启用状态（0正常 1停用）',
    remark              varchar(500)    default null               comment '备注',
    del_flag            char(1)         default '0'                comment '删除标志',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    primary key (customer_id),
    unique key uk_odm_customer_code (customer_code),
    key idx_odm_customer_name (customer_name),
    key idx_odm_customer_country (country_id)
) engine=innodb comment='ODM客户主数据';

CREATE TABLE IF NOT EXISTS odm_brand (
    brand_id                 bigint(20)      not null                   comment '品牌ID',
    brand_code               varchar(64)     default null               comment '品牌编码（可空）',
    brand_name               varchar(200)    not null                   comment '品牌名称',
    customer_id              bigint(20)      not null                   comment '所属客户 → odm_customer',
    brand_positioning        varchar(500)    default null               comment '品牌定位',
    competing_brands         varchar(500)    default null               comment '对标/竞对',
    consumer_groups          varchar(500)    default null               comment '消费人群',
    content_level            varchar(128)    default null               comment '内容物等级',
    banned_raw_materials     varchar(500)    default null               comment '禁用原料',
    inspection_requirement   char(1)         default null               comment '特殊检验要求（1是2否）',
    testing_standards        varchar(500)    default null               comment '检验标准说明',
    regulatory_standards     char(1)         default null               comment '法规标准（1欧2美3澳4日）',
    sales_area               varchar(256)    default null               comment '销售区域摘要',
    sales_channels           char(1)         default null               comment '销售渠道（1线上2线下3线上&线下）',
    vegetarian_recipe        char(1)         default null               comment '素食配方（1Yes2No）',
    owner_user_id            bigint(20)      default null               comment '负责人',
    status                   char(1)         default '0'                comment '启用状态',
    remark                   varchar(500)    default null               comment '备注',
    del_flag                 char(1)         default '0'                comment '删除标志',
    create_dept              bigint(20)      default null               comment '创建部门',
    create_by                bigint(20)      default null               comment '创建者',
    create_time              datetime                                   comment '创建时间',
    update_by                bigint(20)      default null               comment '更新者',
    update_time              datetime                                   comment '更新时间',
    primary key (brand_id),
    unique key uk_odm_brand_code (brand_code),
    key idx_odm_brand_customer (customer_id),
    key idx_odm_brand_name (brand_name)
) engine=innodb comment='ODM品牌主数据（彩妆销售品牌）';

-- 常用国家种子（幂等：按 country_code 存在则跳过）
INSERT INTO odm_country (country_id, country_code, country_name, country_name_en, phone_code, order_num, status, del_flag, create_time)
SELECT 1761700000000000001, 'CN', '中国', 'China', '86', 1, '0', '0', sysdate() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM odm_country WHERE country_code='CN');
INSERT INTO odm_country (country_id, country_code, country_name, country_name_en, phone_code, order_num, status, del_flag, create_time)
SELECT 1761700000000000002, 'US', '美国', 'United States', '1', 2, '0', '0', sysdate() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM odm_country WHERE country_code='US');
INSERT INTO odm_country (country_id, country_code, country_name, country_name_en, phone_code, order_num, status, del_flag, create_time)
SELECT 1761700000000000003, 'GB', '英国', 'United Kingdom', '44', 3, '0', '0', sysdate() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM odm_country WHERE country_code='GB');
INSERT INTO odm_country (country_id, country_code, country_name, country_name_en, phone_code, order_num, status, del_flag, create_time)
SELECT 1761700000000000004, 'AU', '澳大利亚', 'Australia', '61', 4, '0', '0', sysdate() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM odm_country WHERE country_code='AU');
INSERT INTO odm_country (country_id, country_code, country_name, country_name_en, phone_code, order_num, status, del_flag, create_time)
SELECT 1761700000000000005, 'JP', '日本', 'Japan', '81', 5, '0', '0', sysdate() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM odm_country WHERE country_code='JP');
INSERT INTO odm_country (country_id, country_code, country_name, country_name_en, phone_code, order_num, status, del_flag, create_time)
SELECT 1761700000000000006, 'DE', '德国', 'Germany', '49', 6, '0', '0', sysdate() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM odm_country WHERE country_code='DE');
INSERT INTO odm_country (country_id, country_code, country_name, country_name_en, phone_code, order_num, status, del_flag, create_time)
SELECT 1761700000000000007, 'FR', '法国', 'France', '33', 7, '0', '0', sysdate() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM odm_country WHERE country_code='FR');
INSERT INTO odm_country (country_id, country_code, country_name, country_name_en, phone_code, order_num, status, del_flag, create_time)
SELECT 1761700000000000008, 'KR', '韩国', 'Korea', '82', 8, '0', '0', sysdate() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM odm_country WHERE country_code='KR');

-- 纠正国家中文名（幂等；覆盖导入乱码）
UPDATE odm_country SET country_name='中国', update_time=sysdate() WHERE country_code='CN';
UPDATE odm_country SET country_name='美国', update_time=sysdate() WHERE country_code='US';
UPDATE odm_country SET country_name='英国', update_time=sysdate() WHERE country_code='GB';
UPDATE odm_country SET country_name='澳大利亚', update_time=sysdate() WHERE country_code='AU';
UPDATE odm_country SET country_name='日本', update_time=sysdate() WHERE country_code='JP';
UPDATE odm_country SET country_name='德国', update_time=sysdate() WHERE country_code='DE';
UPDATE odm_country SET country_name='法国', update_time=sysdate() WHERE country_code='FR';
UPDATE odm_country SET country_name='韩国', update_time=sysdate() WHERE country_code='KR';
