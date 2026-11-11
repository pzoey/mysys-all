import type { LocationQuery } from 'vue-router';
import type { GridFilterCondition } from '@/components/BizDataGrid/types';

/**
 * 与 ruoyi-odm 的 OdmLtcObjectMap 同一套路径和权限。
 * 国家、客户、品牌没有独立详情页，从列表按主键筛过去。
 */
export const odmNav = {
  countryList: '/odm/country',
  customerList: '/odm/customer',
  brandList: '/odm/brand',
  projectList: '/odm/project',
  projectDetail: (id: string | number) => `/odm/project-detail/${id}`,
  taskList: '/odm/task',
  taskDetail: (id: string | number) => `/odm/task-detail/${id}`,
  followList: '/odm/follow',
  followDetail: (id: string | number) => `/odm/follow-detail/${id}`,
  salesProductList: '/odm/sales-product',
  salesProductDetail: (id: string | number) => `/odm/sales-product-detail/${id}`,
  orderDemandList: '/odm/order-demand',
  orderDemandDetail: (id: string | number) => `/odm/order-demand-detail/${id}`
};

export const odmPerm = {
  countryList: 'odm:country:list',
  customerList: 'odm:customer:list',
  brandList: 'odm:brand:list',
  projectList: 'odm:project:list',
  projectQuery: 'odm:project:query',
  taskList: 'odm:task:list',
  taskQuery: 'odm:task:query',
  followList: 'odm:follow:list',
  followQuery: 'odm:follow:query',
  salesProductList: 'odm:salesProduct:list',
  salesProductQuery: 'odm:salesProduct:query',
  orderDemandList: 'odm:orderDemand:list',
  orderDemandQuery: 'odm:orderDemand:query'
};

export const queryText = (query: LocationQuery, key: string) => {
  const raw = query[key];
  const value = Array.isArray(raw) ? raw[0] : raw;
  return value == null ? '' : String(value).trim();
};

export const idFilter = (field: string, label: string, value: string): GridFilterCondition => ({
  id: field,
  field,
  fieldLabel: label,
  operator: 'eq',
  value,
  displayValue: value
});
