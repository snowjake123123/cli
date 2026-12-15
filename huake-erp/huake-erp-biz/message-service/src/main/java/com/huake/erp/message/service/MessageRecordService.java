package com.huake.erp.message.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.dao.MessageRecordMapper;
import com.huake.erp.message.entity.MessageJump;
import com.huake.erp.message.entity.MessageRecord;
import com.huake.erp.message.vo.MessageRecordVo;
import com.huake.erp.message.vo.MessageStatisticsVo;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 消息记录(MessageRecord)表服务实现类
 *
 * @author sunxk
 * @since 2023-03-29
 */
@Service
public class MessageRecordService extends ServiceImpl<MessageRecordMapper, MessageRecord> {

    @Resource
    private MessageJumpService messageJumpService;
    @Resource
    private MessageInfoLangCommonService messageInfoLangCommonService;

    /**
     * 查看消息详情
     *
     * @param recordId 消息记录id
     * @return #{@link MessageRecord}
     */
    public BaseResult<MessageRecord> queryById(Long recordId) {
        MessageRecord messageRecord = baseMapper.queryById(recordId);
        if (Objects.isNull(messageRecord)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        handlerJump(Collections.singletonList(messageRecord));
        messageInfoLangCommonService.setMessageLangInfo(Collections.singletonList(messageRecord),
                MessageRecord::getMessageId, MessageRecord::setMsgTitle, MessageRecord::setMsgContent);
        return BaseResult.ofSuccess(messageRecord);
    }

    /**
     * 根据消息id查询消息记录
     *
     * @param messageId 消息id
     * @return #{@link MessageRecord}
     */
    public BaseResult<MessageRecord> queryByMessageId(Long messageId) {
        MessageRecord messageRecord = baseMapper.queryByMessageId(messageId, SecurityUtil.getUser().getUserId());
        if (Objects.isNull(messageRecord)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        handlerJump(Collections.singletonList(messageRecord));
        messageInfoLangCommonService.setMessageLangInfo(Collections.singletonList(messageRecord),
                MessageRecord::getMessageId, MessageRecord::setMsgTitle, MessageRecord::setMsgContent);
        return BaseResult.ofSuccess(messageRecord);
    }


    /**
     * 分页查询
     *
     * @param recordVo 分页查询条件
     * @return 查询结果
     */
    public BaseResult<Page<MessageRecord>> getPage(MessageRecordVo recordVo) {
        int pageNum = recordVo.getPageNum();
        int pageSize = recordVo.getPageSize();

        Page<MessageRecord> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        recordVo.setUserId(user.getUserId());
        recordVo.setOrgId(user.getOrgId());
        recordVo.setLang(UserLocaleContextHolder.getLocale().getLanguage());
        if (recordVo.getEndTime() != null) {
            recordVo.setEndTime(DateUtil.offsetDay(recordVo.getEndTime(), 1));
        }
        Page<MessageRecord> result = baseMapper.getPage(page, recordVo);
        // 设置跳转信息
        handlerJump(result.getRecords());
        return BaseResult.ofSuccess(result);
    }


    /**
     * 更新是否已读状态
     *
     * @param isRead    true-已读 false-未读
     * @param recordIds 消息记录id
     * @return 实例对象
     */
    public boolean updateReadStatus(boolean isRead, List<Long> recordIds) {
        if (CollUtil.isEmpty(recordIds)) {
            return false;
        }
        LambdaUpdateWrapper<MessageRecord> luq = new LambdaUpdateWrapper<>();
        luq.set(MessageRecord::getIsRead, isRead);
        Date date = new Date();
        luq.set(MessageRecord::getReadTime, date);
        luq.set(MessageRecord::getUpdateTime, date);
        luq.in(MessageRecord::getRecordId, recordIds);
        return super.update(luq);
    }

    /**
     * 通过messageId更新已读状态
     *
     * @param messageId 消息ID
     * @return 实例对象
     */
    public boolean updateReadStatusByMsgId(Long messageId) {
        LambdaUpdateWrapper<MessageRecord> luq = new LambdaUpdateWrapper<>();
        Date date = new Date();
        luq.set(MessageRecord::getIsRead, true);
        luq.set(MessageRecord::getReadTime, date);
        luq.set(MessageRecord::getUpdateTime, date);
        luq.eq(MessageRecord::getMessageId, messageId);
        luq.eq(MessageRecord::getUserId, SecurityUtil.getUser().getUserId());
        return super.update(luq);
    }


    /**
     * 全部更新为已读
     *
     * @return 实例对象
     */
    public boolean updateAllRead() {
        LambdaUpdateWrapper<MessageRecord> luq = new LambdaUpdateWrapper<>();
        luq.set(MessageRecord::getIsRead, true);
        luq.set(MessageRecord::getReadTime, new Date());
        luq.set(MessageRecord::getUserId, SecurityUtil.getUser().getUserId());
        return super.update(luq);
    }

    /**
     * 通过主键删除数据
     *
     * @param ids 主键
     * @return 是否成功
     */
    public BaseResult<Object> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        return BaseResult.ofSuccess(baseMapper.deleteMessageRecord(ids));
    }


    /**
     * 我授权范围内的未读消息概览
     *
     * @return 查询结果
     */
    public BaseResult<MessageStatisticsVo> getMyStatistics() {
        SecurityUserInfo user = SecurityUtil.getUser();
        KeywordVo keywordVo = new KeywordVo();
        keywordVo.setOrgId(user.getOrgId());
        return BaseResult.ofSuccess(baseMapper.getMyStatistics(keywordVo, user.getUserId()));
    }


    /**
     * 消息放入回收站
     *
     * @param ids 主键
     * @return 是否成功
     */
    public BaseResult<Object> recycle(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.OPERATE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<MessageRecord> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(MessageRecord::getRecordId, ids);
        wrapper.set(MessageRecord::getIsRecycle, true);
        return BaseResult.ofSuccess(baseMapper.update(wrapper));
    }


    /**
     * 恢复消息
     *
     * @param ids 主键
     * @return 是否成功
     */
    public BaseResult<Object> restore(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.OPERATE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<MessageRecord> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(MessageRecord::getRecordId, ids);
        wrapper.set(MessageRecord::getIsRecycle, false);
        wrapper.set(MessageRecord::getIsRead, false);
        return BaseResult.ofSuccess(baseMapper.update(wrapper));
    }


    /**
     * 清空回收站
     *
     * @return 删除是否成功
     */
    public BaseResult<Integer> emptyRecycle() {
        Long userId = SecurityUtil.getUser().getUserId();
        return BaseResult.ofSuccess(baseMapper.emptyRecycle(userId));
    }

    /**
     * 我的未读消息数
     *
     * @return 未读消息数
     */
    public BaseResult<Integer> getMyUnread() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(baseMapper.getMyUnread(user.getUserId(), user.getOrgId()));
    }

    /**
     * 消息跳转获取
     *
     * @param records 消息记录
     */
    private void handlerJump(List<MessageRecord> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> messageIdList = records.stream().map(MessageRecord::getMessageId).toList();
        List<MessageJump> messageJumpList = messageJumpService.getJumpByMessageIdList(messageIdList);
        Map<Long, List<MessageJump>> jumpMap = messageJumpList.stream().collect(Collectors.groupingBy(MessageJump::getMessageId));
        records.forEach(record -> {
            record.setMessageJumpList(jumpMap.getOrDefault(record.getMessageId(), Lists.newArrayList()));
            if (CollUtil.isEmpty(record.getMessageJumpList())) {
                record.setIsJump(false);
            }
        });
    }

    public List<MessageRecord> getRecordIdsByMessageIds(List<Long> messageIds) {
        if (CollUtil.isEmpty(messageIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<MessageRecord>().in(MessageRecord::getMessageId, messageIds));
    }
}

