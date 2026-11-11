import { describe, expect, it } from 'vitest';
import { odmNav, odmPerm } from './objectNav';

describe('ODM 对象导航', () => {
  it('八个对象都能回到已有列表或详情', () => {
    expect(odmNav.countryList).toBe('/odm/country');
    expect(odmNav.customerList).toBe('/odm/customer');
    expect(odmNav.brandList).toBe('/odm/brand');
    expect(odmNav.projectDetail(8)).toBe('/odm/project-detail/8');
    expect(odmNav.taskDetail(9)).toBe('/odm/task-detail/9');
    expect(odmNav.followDetail(10)).toBe('/odm/follow-detail/10');
    expect(odmNav.salesProductDetail(11)).toBe('/odm/sales-product-detail/11');
    expect(odmNav.orderDemandDetail(12)).toBe('/odm/order-demand-detail/12');
    expect(odmPerm.followQuery).toBe('odm:follow:query');
    expect(odmPerm.salesProductQuery).toBe('odm:salesProduct:query');
  });
});
