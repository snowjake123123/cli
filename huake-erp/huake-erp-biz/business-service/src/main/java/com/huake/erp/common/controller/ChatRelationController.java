package com.huake.erp.common.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.entity.ArchiveContactVO;
import com.huake.erp.common.entity.ChatRecordQueryDTO;
import com.huake.erp.common.entity.ChatRecordVO;
import com.huake.erp.common.entity.WhatsAppAccountVO;
import com.huake.erp.common.service.ChatRelationService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 聊天关联关系管理控制层
 **/
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "chat/relation")
@Api(tags = "聊天关联关系管理")
public class ChatRelationController {

    @Resource
    private ChatRelationService chatRelationService;

    /**
     * 查询聊天记录分页列表
     *
     * @param query 查询条件
     * @return 查询结果
     */
    @PostMapping(value = "getChatRecordsPage")
    @ApiOperation(value = "查询聊天记录分页列表")
    @SysLog(value = "查询聊天记录分页列表", logType = LogEnumType.QUERY)
    public BaseResult<Page<ChatRecordVO>> getChatRecordsPage(@RequestBody ChatRecordQueryDTO query) {
        return BaseResult.ofSuccess(chatRelationService.getChatRecordsPage(query));
    }

    /**
     * 查询聊天记录列表（不分页，用于导出）
     *
     * @param query 查询条件
     * @return 查询结果
     */
    @PostMapping(value = "getChatRecordsList")
    @ApiOperation(value = "查询聊天记录列表")
    @SysLog(value = "查询聊天记录列表", logType = LogEnumType.QUERY)
    public BaseResult<List<ChatRecordVO>> getChatRecordsList(@RequestBody ChatRecordQueryDTO query) {
        return BaseResult.ofSuccess(chatRelationService.getChatRecordsList(query));
    }

    /**
     * 获取档案联系人列表
     *
     * @param customerName 客户名称（模糊查询）
     * @param contactName  联系人姓名（模糊查询）
     * @return 联系人列表
     */
    @GetMapping("getArchiveContacts")
    @ApiOperation(value = "获取档案联系人列表")
    @SysLog(value = "获取档案联系人列表", logType = LogEnumType.QUERY)
    public BaseResult<List<ArchiveContactVO>> getArchiveContacts(
            @RequestParam(value = "customerName", required = false) String customerName,
            @RequestParam(value = "contactName", required = false) String contactName) {
        return BaseResult.ofSuccess(chatRelationService.getArchiveContacts(customerName, contactName));
    }

    /**
     * 获取WhatsApp账号列表
     *
     * @param accountNo   账号（模糊查询）
     * @param accountType 账号类型
     * @return 账号列表
     */
    @GetMapping("getWhatsAppAccounts")
    @ApiOperation(value = "获取WhatsApp账号列表")
    @SysLog(value = "获取WhatsApp账号列表", logType = LogEnumType.QUERY)
    public BaseResult<List<WhatsAppAccountVO>> getWhatsAppAccounts(
            @RequestParam(value = "accountNo", required = false) String accountNo,
            @RequestParam(value = "accountType", defaultValue = "whatsapp") String accountType) {
        return BaseResult.ofSuccess(chatRelationService.getWhatsAppAccounts(accountNo, accountType));
    }

    /**
     * 清空查询条件
     *
     * @return 清空后的查询条件
     */
    @PostMapping("clearQueryConditions")
    @ApiOperation(value = "清空查询条件")
    @SysLog(value = "清空查询条件", logType = LogEnumType.QUERY)
    public BaseResult<ChatRecordQueryDTO> clearQueryConditions() {
        return BaseResult.ofSuccess(chatRelationService.clearQueryConditions());
    }

    /**
     * 查看消息详细信息
     *
     * @param messageId 消息ID
     * @param accountId 账号ID
     * @return 消息详情
     */
    @GetMapping("getMessageDetail")
    @ApiOperation(value = "查看消息详细信息")
    @SysLog(value = "查看消息详细信息", logType = LogEnumType.QUERY)
    public BaseResult<Map<String, Object>> getMessageDetail(
            @RequestParam("messageId") Long messageId,
            @RequestParam("accountId") Long accountId) {
        return BaseResult.ofSuccess(chatRelationService.getMessageDetail(messageId, accountId));
    }
}
