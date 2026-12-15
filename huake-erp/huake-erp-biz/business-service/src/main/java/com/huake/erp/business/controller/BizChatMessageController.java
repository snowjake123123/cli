package com.huake.erp.business.controller;

import com.huake.erp.business.entity.BizChatMessage;
import com.huake.erp.business.service.BizChatMessageService;
import com.huake.erp.business.vo.resp.BizChatMessageReceiptDetailVo;
import com.huake.erp.business.vo.resp.BizChatMessageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 聊天记录(BizChatMessage)表控制层
 *
 * @author sunxk
 * @since 2023-03-27
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "chat/message/{billId}")
@Api(tags = "询价纪要聊天记录")
public class BizChatMessageController {

    @Resource
    private BizChatMessageService bizChatMessageService;

    /**
     * 聊天记录列表查询
     *
     * @param billId 询价单id
     * @return 查询结果
     */
    @GetMapping("list")
    @ApiOperation(value = "聊天记录列表查询")
    public BaseResult<List<BizChatMessageVo>> getMessageList(
            @PathVariable("billId") Long billId,
            @RequestParam(value = "includeRecalled", defaultValue = "false") boolean includeRecalled,
            @RequestParam(value = "includeReadReceipt", defaultValue = "false") boolean includeReadReceipt) {
        return this.bizChatMessageService.getMessageList(billId, includeRecalled, includeReadReceipt);
    }

    @PostMapping("read/all")
    @ApiOperation(value = "当前用户将该聊天消息全部标记为已读")
    public BaseResult<Integer> markAllRead(@PathVariable("billId") Long billId) {
        return bizChatMessageService.markAllRead(billId);
    }

    @GetMapping("{messageId}/receipt")
    @ApiOperation(value = "查询单条消息已读未读人员")
    public BaseResult<BizChatMessageReceiptDetailVo> receiptDetail(
            @PathVariable("billId") Long billId,
            @PathVariable("messageId") Long messageId) {
        return bizChatMessageService.getReceiptDetail(billId, messageId);
    }


    /**
     * 新增数据
     *
     * @param bizChatMessage 实体
     * @param billId         询价单id
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增聊天记录")
    @SysLog(value = "新增聊天记录", logType = LogEnumType.INSERT)
    public BaseResult<List<BizChatMessage>> add(@PathVariable("billId") Long billId,
                                                @Validated @RequestBody BizChatMessage bizChatMessage) {
        return this.bizChatMessageService.addMessage(billId, bizChatMessage);
    }

    /**
     * 删除数据
     *
     * @param messageId 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除聊天记录")
    @SysLog(value = "删除聊天记录", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteMessage(@PathVariable("billId") Long billId,
                                            @RequestParam("messageId") Long messageId) {
        return this.bizChatMessageService.deleteMessage(billId, messageId);
    }

}

