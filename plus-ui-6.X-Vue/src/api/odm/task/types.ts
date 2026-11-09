export interface OdmTaskVO extends BaseEntity {
  taskId: string | number; projectId: string | number; projectCode?: string; projectName?: string;
  taskCode?: string; taskName: string; taskType?: string; businessStage?: string; taskSbu?: string;
  demandDesc?: string; targetQty?: number; targetPrice?: number; targetAmount?: number; confirmPrice?: number;
  currency?: string; planOrderDate?: string; adjustConfig?: string; ownerUserId?: string | number;
  ownerUserName?: string; status: string; remark?: string;
}
export interface OdmTaskQuery extends PageQuery {
  projectId?: string | number; taskCode?: string; taskName?: string; taskType?: string; businessStage?: string; status?: string;
}
export interface OdmTaskForm {
  taskId?: string | number; projectId?: string | number; taskCode?: string; taskName: string; taskType?: string;
  businessStage?: string; taskSbu?: string; demandDesc?: string; targetQty?: number | string; targetPrice?: number | string;
  targetAmount?: number | string; confirmPrice?: number | string; currency?: string; planOrderDate?: string;
  adjustConfig?: string; ownerUserId?: string | number; status: string; remark?: string;
}
