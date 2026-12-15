package com.huake.erp.message.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.message.entity.MessageRecord;
import com.huake.erp.message.service.MessageRecordService;
import com.huake.erp.message.vo.MessageRecordVo;
import com.huake.erp.message.vo.MessageStatisticsVo;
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
 * 消息内容表(MessageInfo)表控制层
 *
 * @author sunxk
 * @since 2023-03-29
 */
@RestController
@RequestMapping(ApiUrlConstant.MESSAGE + "record")
@Api(tags = "消息推送内容")
public class MessageRecordController {

    @Resource
    private MessageRecordService messageRecordService;


    /**
     * 消息详情
     *
     * @param recordId 消息记录id
     * @return 查询结果
     */
    @GetMapping("detail/{recordId}")
    @ApiOperation(value = "查看消息详情")
    public BaseResult<MessageRecord> messageDetail(@PathVariable Long recordId) {
        return messageRecordService.queryById(recordId);
    }


    /**
     * 根据消息id获取消息详情
     *
     * @param messageId 消息id
     * @return 查询结果
     */
    @GetMapping("detail/msg/{messageId}")
    @ApiOperation(value = "查看消息详情")
    public BaseResult<MessageRecord> messageMsgDetail(@PathVariable Long messageId) {
        return messageRecordService.queryByMessageId(messageId);
    }


    /**
     * 我的消息列表
     *
     * @param recordVo 分页查询条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "我的消息列表")
    public BaseResult<Page<MessageRecord>> getPage(@Validated @RequestBody MessageRecordVo recordVo) {
        return messageRecordService.getPage(recordVo);
    }

    /**
     * 我的未读消息数
     *
     * @return 未读消息数
     */
    @GetMapping("unread")
    @ApiOperation(value = "首页-我的未读消息数")
    public BaseResult<Integer> getMyUnread() {
        return messageRecordService.getMyUnread();
    }

    /**
     * 我授权范围内的未读消息概览
     *
     * @return 查询结果
     */
    @GetMapping("statistics")
    @ApiOperation(value = "我授权范围内的未读消息概览")
    public BaseResult<MessageStatisticsVo> getMyStatistics() {
        return messageRecordService.getMyStatistics();
    }


    /**
     * 更新消息已读状态
     *
     * @param recordIds  消息记录ids
     * @param readStatus 是否已读
     * @return 新增结果
     */
    @PostMapping(value = "read")
    @ApiOperation(value = "更新消息已读状态")
    public BaseResult<Boolean> updateReadStatus(@RequestBody List<Long> recordIds,
                                                @RequestParam("readStatus") Boolean readStatus) {
        return BaseResult.ofSuccess(messageRecordService.updateReadStatus(readStatus, recordIds));
    }


    /**
     * 更新消息已读状态
     *
     * @param messageId 消息记录ids
     * @return 新增结果
     */
    @PostMapping(value = "read/message/{messageId}")
    @ApiOperation(value = "更新消息已读状态")
    public BaseResult<Boolean> updateReadStatusByMsgId(@PathVariable Long messageId) {
        return BaseResult.ofSuccess(messageRecordService.updateReadStatusByMsgId(messageId));
    }


    /**
     * 全部更新为已读
     *
     * @return 新增结果
     */
    @PostMapping(value = "read/all")
    @ApiOperation(value = "全部更新为已读")
    public BaseResult<Boolean> updateAllRead() {
        return BaseResult.ofSuccess(messageRecordService.updateAllRead());
    }


    /**
     * 物理删除消息记录
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "物理删除消息记录")
    @SysLog(value = "物理删除消息记录", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteByIds(@RequestBody List<Long> ids) {
        return messageRecordService.deleteByIds(ids);
    }

    /**
     * 消息放入回收站
     *
     * @param ids 主键
     * @return 是否成功
     */
    @PostMapping(value = "recycle")
    @ApiOperation(value = "消息放入回收站")
    @SysLog(value = "消息放入回收站", logType = LogEnumType.DEL)
    public BaseResult<Object> recycle(@RequestBody List<Long> ids) {
        return messageRecordService.recycle(ids);
    }

    /**
     * 恢复消息
     *
     * @param ids 主键
     * @return 是否成功
     */
    @PostMapping(value = "restore")
    @ApiOperation(value = "恢复消息")
    public BaseResult<Object> restore(@RequestBody List<Long> ids) {
        return messageRecordService.restore(ids);
    }


    /**
     * 清空回收站
     *
     * @return 删除是否成功
     */
    @PostMapping(value = "recycle/empty")
    @ApiOperation(value = "清空回收站")
    @SysLog(value = "清空回收站", logType = LogEnumType.DEL)
    public BaseResult<Integer> emptyRecycle() {
        return messageRecordService.emptyRecycle();
    }

}

