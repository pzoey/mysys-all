export interface OdmProjectVO extends BaseEntity {
  projectId: string | number;
  projectCode: string;
  projectName: string;
  projectDesc?: string;
  customerId?: string | number;
  customerName?: string;
  brandId?: string | number;
  brandName?: string;
  arUserId?: string | number;
  srUserId?: string | number;
  frUserId?: string | number;
  ownerUserId?: string | number;
  arUserName?: string;
  srUserName?: string;
  frUserName?: string;
  ownerUserName?: string;
  projectStage?: string;
  manageStatus?: string;
  projectYear?: string;
  currency?: string;
  salesCountryId?: string | number;
  salesCountryName?: string;
  /** 历史字段，只读兼容，禁止新写 */
  salesToCountry?: string;
  targetQty?: number;
  targetAmount?: number;
  planCompleteDate?: string;
  pauseAt?: string;
  pauseDaysAccum?: number;
  status: string;
  remark?: string;
  hasTasks?: boolean;
  taskCount?: number;
  completedTaskCount?: number;
  inProgressTaskCount?: number;
  pendingAcceptFollowCount?: number;
  overdueTaskCount?: number;
  stageProgressPct?: number;
}

export interface OdmProjectQuery extends PageQuery {
  projectCode?: string;
  projectName?: string;
  customerName?: string;
  customerId?: string | number;
  brandId?: string | number;
  projectStage?: string;
  manageStatus?: string;
  status?: string;
}

export interface OdmProjectForm {
  projectId?: string | number;
  projectCode: string;
  projectName: string;
  projectDesc?: string;
  customerId?: string | number;
  customerName?: string;
  brandId?: string | number;
  brandName?: string;
  arUserId?: string | number;
  srUserId?: string | number;
  frUserId?: string | number;
  ownerUserId?: string | number;
  projectStage?: string;
  manageStatus?: string;
  projectYear?: string;
  currency?: string;
  salesCountryId?: string | number;
  salesCountryName?: string;
  targetQty?: number | string;
  targetAmount?: number | string;
  planCompleteDate?: string;
  status: string;
  remark?: string;
}
