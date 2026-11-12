package org.dromara.odm.controller;
import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.odm.domain.bo.*;
import org.dromara.odm.domain.vo.*;
import org.dromara.odm.service.IOdmMessageCenterService;
import org.dromara.odm.service.impl.OdmMessageSyncService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
/** D19 页面接口；所有业务权限同时在共享服务入口检查。 */
@RestController @RequestMapping("/odm/messageCenter") @RequiredArgsConstructor
public class OdmMessageCenterController extends BaseController {
    private final IOdmMessageCenterService service;
    private final OdmMessageSyncService sync;
    @SaCheckPermission("odm:customerMessage:list") @GetMapping("/messages")
    public R<PageResult<OdmCustomerMessageVo>> messages(OdmMessageQueryBo q,PageQuery page){return R.ok(service.messages(q,page));}
    @SaCheckPermission("odm:customerMessage:query") @GetMapping("/messages/{id}")
    public R<OdmMessageDetailVo> message(@PathVariable Long id){return R.ok(service.detail(id,true,true));}
    @SaCheckPermission("odm:customerMessage:query") @GetMapping("/thread")
    public R<List<OdmCustomerMessageVo>> thread(Long threadId,Long messageId){return R.ok(service.thread(threadId,messageId));}
    @SaCheckPermission("odm:customerMessage:edit") @Log(title="客户消息处理",businessType=BusinessType.UPDATE) @RepeatSubmit @PutMapping("/status")
    public R<OdmCustomerMessageVo> status(@RequestBody OdmMessageStatusBo r){return R.ok(service.status(r));}
    @SaCheckPermission("odm:customerMessage:link") @Log(title="客户消息关联",businessType=BusinessType.UPDATE) @RepeatSubmit @PostMapping("/messages/{id}/relations")
    public R<List<OdmMessageRelationVo>> link(@PathVariable Long id,@RequestBody OdmMessageRelationBo r){return R.ok(service.link(id,r));}
    @SaCheckPermission("odm:customerMessage:link") @Log(title="客户消息解除关联",businessType=BusinessType.UPDATE) @DeleteMapping("/messages/{id}/relations/{relationId}")
    public R<Void> unlink(@PathVariable Long id,@PathVariable Long relationId){service.unlink(id,relationId);return R.ok();}
    @SaCheckPermission("odm:customerMessage:analyze") @Log(title="客户消息AI分析",businessType=BusinessType.INSERT) @RepeatSubmit @PostMapping("/analyses")
    public R<OdmMessageAnalysisVo> analysis(@RequestBody OdmMessageAnalysisBo r){return R.ok(service.analysis(r));}
    @SaCheckPermission("odm:customerMessage:confirm") @Log(title="客户消息审批结果归档",businessType=BusinessType.UPDATE) @RepeatSubmit @PostMapping("/confirm")
    public R<OdmMessageAnalysisVo> confirm(@RequestBody OdmMessageConfirmationBo r){return R.ok(service.confirm(r));}
    @SaCheckPermission("odm:communication:list") @GetMapping("/communications")
    public R<PageResult<OdmCustomerCommunicationVo>> communications(OdmMessageQueryBo q,PageQuery page){return R.ok(service.communications(q,page));}
    @SaCheckPermission("odm:communication:query") @GetMapping("/communications/{id}")
    public R<OdmCommunicationDetailVo> communication(@PathVariable Long id){return R.ok(service.communication(id));}
    @SaCheckPermission("odm:communication:add") @Log(title="客户消息沟通",businessType=BusinessType.INSERT) @RepeatSubmit @PostMapping("/communications")
    public R<OdmCustomerCommunicationVo> communication(@RequestBody OdmCustomerCommunicationBo r){return R.ok(service.createCommunication(r));}
    @SaCheckPermission("odm:contact:list") @GetMapping("/contacts")
    public R<List<OdmCustomerContactVo>> contacts(Long customerId){return R.ok(service.contacts(customerId));}
    @SaCheckPermission("odm:contact:add") @Log(title="客户联系人",businessType=BusinessType.INSERT) @RepeatSubmit @PostMapping("/contacts")
    public R<OdmCustomerContactVo> contact(@RequestBody OdmCustomerContactBo r){return R.ok(service.saveContact(r));}
    @SaCheckPermission("odm:contact:edit") @Log(title="客户联系人",businessType=BusinessType.UPDATE) @RepeatSubmit @PutMapping("/contacts")
    public R<OdmCustomerContactVo> updateContact(@RequestBody OdmCustomerContactBo r){return R.ok(service.saveContact(r));}
    @SaCheckPermission("odm:messageAccount:list") @GetMapping("/accounts")
    public R<List<OdmMessageAccountVo>> accounts(){return R.ok(service.accounts());}
    @SaCheckPermission("odm:messageAccount:edit") @Log(title="邮件渠道账户",businessType=BusinessType.UPDATE) @RepeatSubmit @PostMapping("/accounts")
    public R<OdmMessageAccountVo> account(@RequestBody OdmMessageAccountBo r){return R.ok(service.saveAccount(r));}
    @SaCheckPermission("odm:messageAccount:sync") @Log(title="邮件同步",businessType=BusinessType.UPDATE) @RepeatSubmit @PostMapping("/accounts/{id}/sync")
    public R<OdmMessageSyncVo> sync(@PathVariable Long id){return R.ok(sync.sync(id));}
    @SaCheckPermission("odm:messageAccount:list") @GetMapping("/accounts/{id}/sync")
    public R<List<OdmMessageSyncVo>> syncStatus(@PathVariable Long id){return R.ok(service.syncStatus(id,null,null));}
    @SaCheckPermission("odm:task:add") @Log(title="消息转线索任务",businessType=BusinessType.INSERT) @RepeatSubmit @PostMapping("/leadTask")
    public R<Long> lead(@RequestBody OdmMessageLeadTaskBo r){return R.ok(service.createLeadTask(r));}
    @SaCheckPermission("odm:file:list") @GetMapping("/attachments")
    public R<List<OdmMessageAttachmentVo>> attachments(String sourceType,Long sourceId){return R.ok(service.attachments(sourceType,sourceId));}
    @SaCheckPermission("odm:file:add") @Log(title="消息沟通附件",businessType=BusinessType.INSERT) @RepeatSubmit @PostMapping("/attachments")
    public R<Void> attachment(String sourceType,Long sourceId,Long ossId){service.addAttachment(sourceType,sourceId,ossId);return R.ok();}
    @SaCheckPermission("odm:file:remove") @Log(title="消息沟通附件",businessType=BusinessType.DELETE) @DeleteMapping("/attachments/{fileId}")
    public R<Void> removeAttachment(String sourceType,Long sourceId,@PathVariable Long fileId){service.removeAttachment(sourceType,sourceId,fileId);return R.ok();}
}
