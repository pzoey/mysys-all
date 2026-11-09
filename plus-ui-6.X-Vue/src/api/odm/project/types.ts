export interface OdmProjectVO extends BaseEntity {
  projectId: string | number; projectCode: string; projectName: string; projectDesc?: string;
  customerName?: string; brandName?: string; arUserId?: string | number; srUserId?: string | number;
  frUserId?: string | number; ownerUserId?: string | number; arUserName?: string; srUserName?: string;
  frUserName?: string; ownerUserName?: string; projectStage?: string; manageStatus?: string;
  projectYear?: string; currency?: string; salesToCountry?: string; targetQty?: number;
  targetAmount?: number; planCompleteDate?: string; status: string; remark?: string;
}
export interface OdmProjectQuery extends PageQuery {
  projectCode?: string; projectName?: string; customerName?: string; projectStage?: string; manageStatus?: string; status?: string;
}
export interface OdmProjectForm {
  projectId?: string | number; projectCode: string; projectName: string; projectDesc?: string;
  customerName?: string; brandName?: string; arUserId?: string | number; srUserId?: string | number;
  frUserId?: string | number; ownerUserId?: string | number; projectStage?: string; manageStatus?: string;
  projectYear?: string; currency?: string; salesToCountry?: string; targetQty?: number | string;
  targetAmount?: number | string; planCompleteDate?: string; status: string; remark?: string;
}
