export interface OdmFollowVO extends BaseEntity {
  followId: string | number; taskId: string | number; taskName?: string; taskCode?: string;
  projectId?: string | number; projectCode?: string; projectName?: string; followCode?: string;
  followTitle: string; followType?: string; execStatus?: string; designType?: string; sampleType?: string;
  mainUserId?: string | number; mainUserName?: string; requestNote?: string; responseNote?: string;
  confirmNote?: string; planCompleteDate?: string; completeDate?: string; preOrderQty?: number;
  finalPrice?: number; orderPoNum?: string; orderQty?: number; orderDate?: string; status: string; remark?: string;
}
export interface OdmFollowQuery extends PageQuery {
  taskId?: string | number; projectId?: string | number; followTitle?: string; followType?: string; execStatus?: string; status?: string;
}
export interface OdmFollowForm {
  followId?: string | number; taskId?: string | number; projectId?: string | number; followCode?: string;
  followTitle: string; followType?: string; execStatus?: string; designType?: string; sampleType?: string;
  mainUserId?: string | number; requestNote?: string; responseNote?: string; confirmNote?: string;
  planCompleteDate?: string; completeDate?: string; preOrderQty?: number | string; finalPrice?: number | string;
  orderPoNum?: string; orderQty?: number | string; orderDate?: string; status: string; remark?: string;
}
