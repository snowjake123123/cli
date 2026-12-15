package com.huake.erp.business.service.currency;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.business.dao.BaseCurrencySwitchBatchMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.message.service.MessageInfoService;
import com.huake.erp.message.service.MessageTemplateService;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.system.service.OrgBaseCurrencyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 本位币切换终态通知，与批次发送标志同事务持久化，异常交由现有补扫重试。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BaseCurrencySwitchNotificationService {

    @Resource
    private BaseCurrencySwitchBatchMapper batchMapper;
    @Resource
    private MessageInfoService messageInfoService;
    @Resource
    private MessageTemplateService messageTemplateService;
    @Resource
    private OrgBaseCurrencyService orgBaseCurrencyService;

    /**
     * 只通知已确认终态的发起人；恢复中不能宣称业务数据未变。
     * 调用方持有同组织执行锁并设置后台租户上下文，失败不会影响已完成切换。
     *
     * @param snapshot 批次及租户组织范围
     */
    @Transactional(rollbackFor = Exception.class)
    public void notifyTerminal(BizBaseCurrencySwitchBatch snapshot) {
        // 1. 必须重读持久化终态，不能使用执行器手中的旧状态。
        BizBaseCurrencySwitchBatch batch = batchMapper.selectById(snapshot.getId());
        if (batch == null || !Objects.equals(batch.getTenantId(), snapshot.getTenantId())
                || !Objects.equals(batch.getOrgId(), snapshot.getOrgId())
                || !List.of(3, 5, 7).contains(batch.getStatus())
                || Objects.equals(batch.getResultNotificationSent(), 1)) {
            return;
        }
        // 持有组织执行锁时终态不再有金额写入；解冻未成功不能通知用户已可正常使用。
        if (RedisUtil.strExistKey(SecCacheKey.ORG_BASE_CURRENCY_SWITCH_FROZEN + batch.getOrgId())) {
            log.warn("本位币终态尚未解冻，延后通知，batchId = {}", batch.getId());
            return;
        }
        if (!JHLongUtil.isNotNullOrZero(batch.getOperatorId())) {
            log.error("本位币切换终态缺少发起人，保留待通知，batchId = {}", batch.getId());
            return;
        }
        boolean success = Objects.equals(batch.getStatus(), 3);
        String current = orgBaseCurrencyService.getOrgBaseCurrency(batch.getOrgId(), batch.getTenantId());
        if (!success && !Objects.equals(current, batch.getFromCurrencyName())) {
            // 旧计划原币已变化时，不能向用户承诺当前仍为原币，需人工核对。
            log.error("本位币失败通知币别核对不符，保留待通知，batchId = {}, current = {}", batch.getId(), current);
            return;
        }
        MessageKeyEnum key = success ? MessageKeyEnum.BASE_CURRENCY_SWITCH_SUCCESS_MSG
                : MessageKeyEnum.BASE_CURRENCY_SWITCH_FAILURE_MSG;
        if (messageTemplateService.queryByKey(key.getMsgKey()) == null) {
            throw new IllegalStateException("BASE_CURRENCY_NOTIFICATION_TEMPLATE_MISSING:" + key.getMsgKey());
        }
        // 2. CAS 与消息、接收人、多语言记录共用本地事务，数据库失败时一起回滚。
        int claimed = batchMapper.update(null, Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                .set(BizBaseCurrencySwitchBatch::getResultNotificationSent, 1)
                .eq(BizBaseCurrencySwitchBatch::getId, batch.getId())
                .eq(BizBaseCurrencySwitchBatch::getTenantId, batch.getTenantId())
                .eq(BizBaseCurrencySwitchBatch::getOrgId, batch.getOrgId())
                .eq(BizBaseCurrencySwitchBatch::getStatus, batch.getStatus())
                .eq(BizBaseCurrencySwitchBatch::getResultNotificationSent, 0));
        if (claimed != 1) {
            return;
        }
        MessagePushParam param = new MessagePushParam(List.of(batch.getOperatorId()), batch.getTenantId(), batch.getOrgId());
        param.setBodyParam(new MessageBodyParam(new Object[]{batch.getFromCurrencyName(), batch.getToCurrencyName()}));
        param.setIsPersistence(true);
        // shortcut: 即时弹窗沿用既有Redis机制；需要与数据库原子提交时再接事务消息。
        messageInfoService.pushMessage(key, param);
        log.info("本位币切换结果通知已生成，batchId = {}, operatorId = {}, status = {}",
                batch.getId(), batch.getOperatorId(), batch.getStatus());
    }
}
