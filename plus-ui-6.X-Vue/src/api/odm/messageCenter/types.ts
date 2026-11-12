export type Id = string | number;
export interface CustomerContact {
  contactId: Id;
  customerId?: Id;
  contactName?: string;
  email?: string;
  phone?: string;
  position?: string;
  status?: string;
}
export interface MessageAccount {
  accountId: Id;
  accountName?: string;
  channel?: string;
  host?: string;
  port?: number;
  username?: string;
  folderName?: string;
  ownerUserId?: Id;
  enabled?: boolean;
  cursor?: string;
  uidValidity?: string;
}
export interface MessageThread {
  threadId: Id;
  accountId?: Id;
  threadKey?: string;
  subject?: string;
}
export interface CustomerMessage {
  customerName?: string;
  assigneeName?: string;
  projectNames?: string;
  leadTaskNames?: string;
  messageId: Id;
  accountId?: Id;
  threadId?: Id;
  externalId?: string;
  rfcMessageId?: string;
  inReplyTo?: string;
  referencesText?: string;
  channel?: string;
  sender?: string;
  subject?: string;
  bodyText?: string;
  bodyHtml?: string;
  rawOssId?: Id;
  receivedAt?: string;
  status?: string;
  customerId?: Id;
  assigneeId?: Id;
  rawContent?: string;
  contentHash?: string;
  originTaskId?: Id;
}
export interface MessageAttachment {
  attachmentId: Id;
  messageId?: Id;
  ossId?: Id;
  contentType?: string;
  fileSize?: Id;
  contentId?: string;
}
export interface MessageParticipant {
  participantId: Id;
  messageId?: Id;
  participantRole?: string;
  address?: string;
  displayName?: string;
}
export interface MessageRelation {
  relationId: Id;
  sourceType?: string;
  sourceId?: Id;
  objectType?: string;
  objectId?: Id;
  analysisId?: Id;
  active?: boolean;
}
export interface CustomerCommunication {
  customerName?: string;
  contactName?: string;
  nextOwnerName?: string;
  communicationId: Id;
  communicationCode?: string;
  requestKey?: string;
  requestHash?: string;
  customerId?: Id;
  contactId?: Id;
  communicationType?: string;
  direction?: string;
  occurredAt?: string;
  subject?: string;
  content?: string;
  participantUserIds?: string;
  nextPlan?: string;
  nextAt?: string;
  nextOwnerId?: Id;
  approvalId?: string;
  approvalSource?: string;
}
export interface CommunicationMessage {
  id: Id;
  communicationId?: Id;
  messageId?: Id;
}
export interface MessageAnalysis {
  analysisId: Id;
  messageId?: Id;
  summary?: string;
  extractedRequirements?: string;
  suggestedRelations?: string;
  confidence?: number | string;
  state?: string;
  approvalSource?: string;
  approvalId?: string;
  approvalHash?: string;
  confirmedSummary?: string;
  confirmedRequirements?: string;
  confirmedBy?: Id;
  confirmedDingUserId?: string;
  confirmedAt?: string;
}
export interface MessageProcessing {
  processingId: Id;
  messageId?: Id;
  action?: string;
  operatorId?: Id;
  dingUserId?: string;
  detail?: string;
}
export interface MessageSync {
  syncId: Id;
  accountId?: Id;
  startedAt?: string;
  finishedAt?: string;
  syncStatus?: string;
  receivedCount?: number;
  duplicateCount?: number;
  failedCount?: number;
  cursorBefore?: string;
  cursorAfter?: string;
  errorCode?: string;
}
export interface Relation { customerId?: Id; brandId?: Id; projectId?: Id; leadTaskId?: Id; }
export interface Query extends PageQuery { keyword?: string; customerId?: Id; contactId?: Id; channel?: string; status?: string; assigneeId?: Id; startTime?: string; endTime?: string; objectType?: string; objectId?: Id; messageId?: Id; }
export interface CommunicationForm { requestKey: string; customerId?: Id; contactId?: Id; communicationType: string; direction: string; occurredAt: string; subject: string; content: string; participantUserIds?: string; nextPlan?: string; nextAt?: string; nextOwnerId?: Id; messageIds?: Id[]; relatedObjects?: Relation[]; attachments?: Id[]; }
export interface Attachment { fileId: Id; ossId: Id; name: string; type?: string; size?: number; previewUrl?: string; }
export interface MessageDetail { message: CustomerMessage; participants: MessageParticipant[]; thread: CustomerMessage[]; attachments: Attachment[]; relations: MessageRelation[]; analyses: MessageAnalysis[]; processing: MessageProcessing[]; }
export interface CommunicationDetail { communication: CustomerCommunication; messages: CustomerMessage[]; relations: MessageRelation[]; attachments: Attachment[]; }
export interface AccountForm { accountId?: Id; accountName: string; channel: string; host: string; port: number; username: string; credentialRef: string; folderName: string; ownerUserId?: Id; enabled: boolean; }
