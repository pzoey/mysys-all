export interface OdmTaskVO extends BaseEntity {
  taskId: string | number;
  projectId: string | number;
  projectCode?: string;
  projectName?: string;
  customerId?: string | number;
  brandId?: string | number;
  customerName?: string;
  brandName?: string;
  taskCode?: string;
  taskName: string;
  taskType?: string;
  businessStage?: string;
  manageStatus?: string;
  taskSbu?: string;
  demandDesc?: string;
  targetQty?: number;
  targetPrice?: number;
  targetAmount?: number;
  confirmPrice?: number;
  currency?: string;
  planOrderDate?: string;
  planCompleteDate?: string;
  completeDate?: string;
  adjustConfig?: string;
  ownerUserId?: string | number;
  ownerUserName?: string;
  pauseAt?: string;
  pauseDaysAccum?: number;
  overdueDays?: number;
  overdueFrozen?: boolean;
  custDesignConfirm?: string;
  custSampleConfirm?: string;
  custPriceConfirm?: string;
  custDeliveryConfirm?: string;
  status: string;
  remark?: string;
}

export interface OdmTaskQuery extends PageQuery {
  projectId?: string | number;
  customerId?: string | number;
  brandId?: string | number;
  taskCode?: string;
  taskName?: string;
  taskType?: string;
  businessStage?: string;
  manageStatus?: string;
  status?: string;
  pendingPromote?: boolean;
}

export interface OdmTaskForm {
  taskId?: string | number;
  projectId?: string | number;
  taskCode?: string;
  taskName: string;
  taskType?: string;
  businessStage?: string;
  manageStatus?: string;
  taskSbu?: string;
  demandDesc?: string;
  targetQty?: number | string;
  targetPrice?: number | string;
  targetAmount?: number | string;
  confirmPrice?: number | string;
  currency?: string;
  planOrderDate?: string;
  planCompleteDate?: string;
  adjustConfig?: string;
  ownerUserId?: string | number;
  status: string;
  remark?: string;
}
