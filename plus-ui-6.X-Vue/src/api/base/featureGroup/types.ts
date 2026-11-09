export interface FeatureGroupVO extends BaseEntity {
  groupId: string | number;
  groupCode: string;
  groupName: string;
  orderNum: number;
  status: string;
  remark?: string;
}

export interface FeatureGroupQuery extends PageQuery {
  groupCode?: string;
  groupName?: string;
  status?: string;
}

export interface FeatureGroupForm {
  groupId?: string | number;
  groupCode: string;
  groupName: string;
  orderNum?: number;
  status: string;
  remark?: string;
}
