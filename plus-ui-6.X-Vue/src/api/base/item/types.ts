export interface ItemImageVO {
  imageId?: string | number;
  itemId?: string | number;
  ossId: string | number;
  url?: string;
  sortNum?: number;
  isCover?: string;
}

export interface ItemVO extends BaseEntity {
  itemId: string | number;
  itemCode: string;
  itemName: string;
  spec?: string;
  summary?: string;
  featureGroupId?: string | number;
  featureGroupName?: string;
  coverOssId?: string | number;
  coverUrl?: string;
  lengthMm?: number;
  widthMm?: number;
  heightMm?: number;
  weightKg?: number;
  unit?: string;
  status: string;
  remark?: string;
  images?: ItemImageVO[];
}

export interface ItemQuery extends PageQuery {
  itemCode?: string;
  itemName?: string;
  featureGroupId?: string | number;
  status?: string;
}

export interface ItemForm {
  itemId?: string | number;
  itemCode: string;
  itemName: string;
  spec?: string;
  summary?: string;
  featureGroupId?: string | number;
  coverOssId?: string | number;
  lengthMm?: number | string;
  widthMm?: number | string;
  heightMm?: number | string;
  weightKg?: number | string;
  unit?: string;
  status: string;
  remark?: string;
  imageOssIds?: Array<string | number>;
}
