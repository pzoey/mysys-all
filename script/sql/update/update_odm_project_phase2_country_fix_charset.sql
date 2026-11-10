-- ODM 国家种子中文名乱码修复（可重复执行）
-- 原因：导入时未用 utf8mb4，UTF-8 被按 latin1/cp1252 双重编码
-- 用法：mysql --default-character-set=utf8mb4 -uroot -p ry-vue < 本文件
SET NAMES utf8mb4;

UPDATE odm_country SET country_name='中国', update_time=sysdate() WHERE country_code='CN';
UPDATE odm_country SET country_name='美国', update_time=sysdate() WHERE country_code='US';
UPDATE odm_country SET country_name='英国', update_time=sysdate() WHERE country_code='GB';
UPDATE odm_country SET country_name='澳大利亚', update_time=sysdate() WHERE country_code='AU';
UPDATE odm_country SET country_name='日本', update_time=sysdate() WHERE country_code='JP';
UPDATE odm_country SET country_name='德国', update_time=sysdate() WHERE country_code='DE';
UPDATE odm_country SET country_name='法国', update_time=sysdate() WHERE country_code='FR';
UPDATE odm_country SET country_name='韩国', update_time=sysdate() WHERE country_code='KR';
