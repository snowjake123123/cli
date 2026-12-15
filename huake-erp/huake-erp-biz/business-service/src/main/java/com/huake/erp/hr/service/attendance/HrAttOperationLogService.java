package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.api.message.BusinessMessage;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.message.OutboxMessageResult;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.hr.dao.attendance.HrAttOperationLogMapper;
import com.huake.erp.hr.entity.attendance.HrAttOperationLog;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.vo.req.attendance.HrAttOperationLogReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOperationLogRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 行政考勤操作日志服务。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Service
@Slf4j
public class HrAttOperationLogService extends ServiceImpl<HrAttOperationLogMapper, HrAttOperationLog> {

    @Resource
    private OutboxService outboxService;

    /**
     * 请求重试复用同一键；按目标ID分片以支持批量设备逐条记账。
     *
     * @param targetId 操作目标ID
     * @return 操作日志幂等键
     */
    public String operationKey(Long targetId) {
        return operationKey(targetId, false);
    }

    /**
     * 对一个请求产生多条记录的批量操作，按目标ID生成独立且可重试的键。
     *
     * @param targetId       操作目标ID
     * @param scopedToTarget 是否按目标区分同一请求内的日志
     * @return 最长128字符的操作日志幂等键
     */
    public String operationKey(Long targetId, boolean scopedToTarget) {
        String requestKey = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            requestKey = attributes.getRequest().getHeader("Idempotency-Key");
        }
        if (StrUtil.isBlank(requestKey)) {
            return String.valueOf(IdWorker.getId());
        }
        String key = scopedToTarget ? requestKey.trim() + ":" + targetId : requestKey.trim();
        // 长请求键不能截掉目标ID，否则同批多条日志会被当成同一条去重。
        if (scopedToTarget && key.length() > 128) {
            return DigestUtil.sha256Hex(requestKey.trim()) + ":" + targetId;
        }
        return key.length() <= 128 ? key : key.substring(0, 128);
    }

    /**
     * 在当前配置事务中登记日志消息；登记失败必须向上抛出以回滚配置。
     *
     * @param record 操作日志及幂等键
     * @param user   当前操作人的安全上下文
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void enqueue(HrAttOperationLog record, SimpleUserInfo user) {
        OutboxMessage message = OutboxMessageUtil.create(record, BusinessMessage.attendanceOperationLog());
        message.setBusinessKey(record.getOperationKey());
        message.setUserInfo(JSON.toJSONString(user));
        OutboxMessageResult result = outboxService.sendMessage(message);
        if (Objects.isNull(result) || !result.isSuccess()) {
            String error = result == null ? "Outbox未返回成功结果" : result.getErrorMessage();
            log.error("登记考勤设置操作日志Outbox失败，operationKey={}，error={}", record.getOperationKey(), error);
            throw new ServiceException(HrErrorCode.HR_ATT_OPERATION_LOG_ENQUEUE_FAILED);
        }
    }

    /**
     * 在当前配置事务中批量登记多条操作日志，任一登记失败回滚配置。
     *
     * @param records 已确定主键及独立幂等键的日志
     * @param user 当前操作人的安全上下文
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void enqueueBatch(List<HrAttOperationLog> records, SimpleUserInfo user) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<OutboxMessage> messages = new ArrayList<>();
        for (HrAttOperationLog record : records) {
            OutboxMessage message = OutboxMessageUtil.create(record, BusinessMessage.attendanceOperationLog());
            message.setBusinessKey(record.getOperationKey());
            message.setUserInfo(JSON.toJSONString(user));
            messages.add(message);
        }
        List<OutboxMessageResult> results = outboxService.sendMessages(messages);
        if (results == null || results.size() != messages.size()
                || results.stream().anyMatch(result -> result == null || !result.isSuccess())) {
            log.error("批量登记考勤设置操作日志Outbox失败，orgId={}，count={}", user.getOrgId(), records.size());
            throw new ServiceException(HrErrorCode.HR_ATT_OPERATION_LOG_ENQUEUE_FAILED);
        }
    }

    /**
     * 消费端幂等落库，数据库唯一键承担并发去重。
     *
     * @param record 待落库的操作日志
     */
    public void consume(HrAttOperationLog record) {
        if (record == null || record.getId() == null || record.getOrgId() == null
                || record.getTenantId() == null || StrUtil.isBlank(record.getOperationKey())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        baseMapper.insertLogIfAbsent(record);
    }

    /**
     * 分页查询操作日志。
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<HrAttOperationLogRespVo>> page(HrAttOperationLogReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setKeyword(StrUtil.trimToNull(reqVo.getKeyword()));
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<HrAttOperationLogRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttOperationLogRespVo> result = baseMapper.selectLogPage(page, reqVo);
        // 回填模块/动作名称，解析 change_json 为结构化列表
        if (CollUtil.isNotEmpty(result.getRecords())) {
            for (HrAttOperationLogRespVo record : result.getRecords()) {
                fillDisplay(record);
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询操作日志详情（查看明细弹窗）。
     *
     * @param id 操作日志ID
     * @return 详情
     */
    public BaseResult<HrAttOperationLogRespVo> detail(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttOperationLog log = getOne(new LambdaQueryWrapper<HrAttOperationLog>()
                .eq(HrAttOperationLog::getId, id)
                .eq(HrAttOperationLog::getOrgId, user.getOrgId()));
        if (Objects.isNull(log)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        HrAttOperationLogRespVo respVo = new HrAttOperationLogRespVo();
        BeanUtil.copyProperties(log, respVo);
        fillDisplay(respVo);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 回填模块/动作名称并解析变更明细。
     *
     * @param respVo 响应对象
     */
    private void fillDisplay(HrAttOperationLogRespVo respVo) {
        HrAttLogModuleEnum moduleEnum = HrAttLogModuleEnum.fromValue(respVo.getModule());
        respVo.setModuleName(moduleEnum != null ? moduleEnum.getName() : null);
        HrAttLogActionEnum actionEnum = HrAttLogActionEnum.fromValue(respVo.getAction());
        respVo.setActionName(actionEnum != null ? actionEnum.getName() : null);
        respVo.setChangeItems(HrAttLogValueFormatter.display(respVo.getModule(), parseChangeJson(respVo.getChangeJson())));
    }

    /**
     * 解析 change_json 为变更项列表。
     *
     * @param changeJson JSON 字符串
     * @return 变更项列表，解析失败返回空列表
     */
    private List<HrAttOperationLogRespVo.ChangeItemVo> parseChangeJson(String changeJson) {
        if (StrUtil.isBlank(changeJson)) {
            return new ArrayList<>();
        }
        try {
            return JSONUtil.toList(changeJson, HrAttOperationLogRespVo.ChangeItemVo.class);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
