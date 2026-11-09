-- 基础数据管理一期（MySQL）
-- 物料大类 / 品号 / 品号相册 / BOM
-- 主键采用 RuoYi-Vue-Plus 惯例：bigint 雪花 ID（ASSIGN_ID），不用字符串 UUID，便于与现有 Mapper/前端一致。
-- 主图：base_item.cover_oss_id、base_item_image.oss_id 存 sys_oss.oss_id；前端用 OSS_ID_TO_URL / ImageUpload。

CREATE TABLE IF NOT EXISTS base_feature_group (
    group_id        bigint(20)      not null                   comment '物料大类ID',
    group_code      varchar(64)     not null                   comment '大类编码（对应 ERP FEATURE_GROUP）',
    group_name      varchar(100)    not null                   comment '大类名称',
    order_num       int(4)          default 0                  comment '显示顺序',
    status          char(1)         default '0'                comment '状态（0正常 1停用）',
    remark          varchar(500)    default null               comment '备注',
    del_flag        char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    create_dept     bigint(20)      default null               comment '创建部门',
    create_by       bigint(20)      default null               comment '创建者',
    create_time     datetime                                   comment '创建时间',
    update_by       bigint(20)      default null               comment '更新者',
    update_time     datetime                                   comment '更新时间',
    primary key (group_id),
    unique key uk_base_feature_group_code (group_code)
) engine=innodb comment = '物料大类（对应 ERP FEATURE_GROUP，ITEM.FEATURE_GROUP_ID 映射）';

CREATE TABLE IF NOT EXISTS base_item (
    item_id           bigint(20)      not null                   comment '品号ID',
    item_code         varchar(64)     not null                   comment '品号编码（对应 ERP ITEM）',
    item_name         varchar(200)    not null                   comment '品名',
    spec              varchar(200)    default null               comment '规格',
    summary           varchar(500)    default null               comment '简述',
    feature_group_id  bigint(20)      default null               comment '物料大类ID（base_feature_group.group_id）',
    cover_oss_id      bigint(20)      default null               comment '主图 OSS ID（sys_oss.oss_id）',
    length_mm         decimal(18,4)   default null               comment '长度mm（可扩展规格列）',
    width_mm          decimal(18,4)   default null               comment '宽度mm（可扩展规格列）',
    height_mm         decimal(18,4)   default null               comment '高度mm（可扩展规格列）',
    weight_kg         decimal(18,4)   default null               comment '重量kg（可扩展规格列）',
    unit              varchar(32)     default null               comment '基本单位',
    status            char(1)         default '0'                comment '状态（0正常 1停用）',
    remark            varchar(500)    default null               comment '备注',
    del_flag          char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    primary key (item_id),
    unique key uk_base_item_code (item_code),
    key idx_base_item_group (feature_group_id)
) engine=innodb comment = '品号/物料（对应 ERP ITEM，补充 ERP/偏 PDM，不替代 ERP）';

CREATE TABLE IF NOT EXISTS base_item_image (
    image_id        bigint(20)      not null                   comment '图片关系ID',
    item_id         bigint(20)      not null                   comment '品号ID',
    oss_id          bigint(20)      not null                   comment 'OSS文件ID（sys_oss.oss_id）',
    sort_num        int(4)          default 0                  comment '排序（越小越靠前）',
    is_cover        char(1)         default 'N'                comment '是否主图（Y/N；与 base_item.cover_oss_id 联动）',
    remark          varchar(200)    default null               comment '备注',
    del_flag        char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    create_dept     bigint(20)      default null               comment '创建部门',
    create_by       bigint(20)      default null               comment '创建者',
    create_time     datetime                                   comment '创建时间',
    update_by       bigint(20)      default null               comment '更新者',
    update_time     datetime                                   comment '更新时间',
    primary key (image_id),
    key idx_base_item_image_item (item_id),
    key idx_base_item_image_oss (oss_id)
) engine=innodb comment = '品号相册图（资源关系表，不塞进 item 单行）';

CREATE TABLE IF NOT EXISTS base_bom (
    bom_id          bigint(20)      not null                   comment 'BOM明细ID',
    parent_item_id  bigint(20)      not null                   comment '父品号ID（成品/半成品）',
    child_item_id   bigint(20)      not null                   comment '子件品号ID',
    quantity        decimal(18,6)   not null default 1         comment '用量',
    unit            varchar(32)     default null               comment '用量单位',
    order_num       int(4)          default 0                  comment '排序',
    status          char(1)         default '0'                comment '状态（0正常 1停用）',
    remark          varchar(500)    default null               comment '备注',
    del_flag        char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    create_dept     bigint(20)      default null               comment '创建部门',
    create_by       bigint(20)      default null               comment '创建者',
    create_time     datetime                                   comment '创建时间',
    update_by       bigint(20)      default null               comment '更新者',
    update_time     datetime                                   comment '更新时间',
    primary key (bom_id),
    key idx_base_bom_parent (parent_item_id),
    key idx_base_bom_child (child_item_id),
    unique key uk_base_bom_parent_child (parent_item_id, child_item_id)
) engine=innodb comment = 'BOM物料组成（对应 ERP BOM；父子品号+用量，初版够用）';
