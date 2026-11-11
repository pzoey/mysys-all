export interface OdmBrandVO extends BaseEntity {
  brandId: string | number;
  brandCode?: string;
  brandName: string;
  customerId: string | number;
  customerName?: string;
  brandPositioning?: string;
  competingBrands?: string;
  consumerGroups?: string;
  contentLevel?: string;
  bannedRawMaterials?: string;
  inspectionRequirement?: string;
  testingStandards?: string;
  regulatoryStandards?: string;
  salesArea?: string;
  salesChannels?: string;
  vegetarianRecipe?: string;
  ownerUserId?: string | number;
  status: string;
  remark?: string;
}
export interface OdmBrandQuery extends PageQuery {
  brandId?: string | number;
  brandCode?: string;
  brandName?: string;
  customerId?: string | number;
  status?: string;
}
export interface OdmBrandForm {
  brandId?: string | number;
  brandCode?: string;
  brandName: string;
  customerId?: string | number;
  brandPositioning?: string;
  competingBrands?: string;
  consumerGroups?: string;
  contentLevel?: string;
  bannedRawMaterials?: string;
  inspectionRequirement?: string;
  testingStandards?: string;
  regulatoryStandards?: string;
  salesArea?: string;
  salesChannels?: string;
  vegetarianRecipe?: string;
  ownerUserId?: string | number;
  status: string;
  remark?: string;
}
