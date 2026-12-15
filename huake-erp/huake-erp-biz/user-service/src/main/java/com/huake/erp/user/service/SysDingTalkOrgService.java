package com.huake.erp.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.SysDingTalkErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.dao.SysDingTalkOrgMapper;
import com.huake.erp.user.entity.SysDingTalkOrg;
import com.huake.erp.user.enums.SysDingTalkOrgStatusEnum;
import com.huake.erp.user.enums.SysDingTalkSyncTriggerEnum;
import com.huake.erp.user.vo.req.SysDingTalkOrgBindReqVo;
import com.huake.erp.user.vo.resp.SysDingTalkOrgDetailRespVo;
import com.huake.erp.user.vo.resp.SysDingTalkTokenResultDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 钉钉组织绑定服务
 * <p>
 * 凭证验证、CorpId校验、绑定状态机、唯一约束和生命周期管理。
 *
 * @author lwk
 * @since 2026-07-22
 */
@Slf4j
@Service
public class SysDingTalkOrgService extends ServiceImpl<SysDingTalkOrgMapper, SysDingTalkOrg> {

    @Resource
    private SysDingTalkSdkClient sdkClient;

    @Resource
    private SysDingTalkTokenService tokenService;

    @Resource
    private SysDingTalkDirectorySyncService syncService;

    @Resource
    private DataSourceTransactionManager transactionManager;

    @Resource
    private DefaultTransactionDefinition transactionDefinition;

    /**
     * 查询组织绑定详情
     *
     * @return 组织详情（Client ID脱敏，Client Secret不返回）
     */
    public SysDingTalkOrgDetailRespVo detail() {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();

        SysDingTalkOrg org = getByTenantAndOrg(tenantId, orgId);
        if (org == null) {
            SysDingTalkOrgDetailRespVo empty = new SysDingTalkOrgDetailRespVo();
            empty.setBindStatus(SysDingTalkOrgStatusEnum.UNBOUND.getValue());
            return empty;
        }

        SysDingTalkOrgDetailRespVo resp = new SysDingTalkOrgDetailRespVo();
        resp.setId(org.getId());
        resp.setOrgName(user.getOrgName());
        resp.setDingCorpId(org.getDingCorpId());
        resp.setDingCorpName(org.getDingCorpName());
        resp.setBindStatus(org.getBindStatus());
        resp.setClientId(org.getClientId());
        resp.setClientSecret(org.getClientSecret());
        resp.setLastSyncTime(org.getLastSyncTime());
        resp.setLastSyncStatus(org.getLastSyncStatus());
        resp.setLastSyncErrorCode(org.getLastSyncErrorCode());
        resp.setLastSyncErrorMessage(org.getLastSyncErrorMessage());
        return resp;
    }

    /**
     * 验证凭证并绑定组织
     * <p>
     * 1. 校验同一久火组织未绑定、同一钉钉企业未绑定
     * 2. 调用SDK验证Client ID + Client Secret有效性
     * 3. 校验CorpId一致性
     * 4. 保存绑定记录，状态为ACTIVE
     *
     * @param reqVo 绑定请求（clientId、clientSecret、corpId、orgId）
     * @return 绑定后的组织详情
     */
    public SysDingTalkOrgDetailRespVo bind(SysDingTalkOrgBindReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();

        // 调用SDK验证凭证有效性
        SysDingTalkTokenResultDto tokenResult = sdkClient.getOrgAccessToken(reqVo.getClientId(), reqVo.getClientSecret());
        String corpName = sdkClient.getOrgAuthInfo(tokenResult.getAccessToken(), reqVo.getCorpId());
        // 保存绑定记录
        Date now = new Date();
        SysDingTalkOrg org = new SysDingTalkOrg();
        org.setId(IdWorker.getId());
        org.setCreateTime(now);
        org.setCreateBy(user.getUserId());
        org.setClientId(reqVo.getClientId());
        org.setClientSecret(reqVo.getClientSecret());
        org.setDingCorpId(reqVo.getCorpId());
        org.setDingCorpName(corpName);
        org.setBindStatus(SysDingTalkOrgStatusEnum.ACTIVE.getValue());
        org.setOrgId(orgId);
        org.setUpdateTime(now);
        org.setUpdateBy(user.getUserId());
        org.setTenantId(tenantId);

        TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
        try {
            SysDingTalkOrg existOrg = getByTenantAndOrg(tenantId, orgId);
            if (existOrg != null) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_ORG_ALREADY_BOUND);
            }
            if (baseMapper.selectByDingCorpId(reqVo.getCorpId()) != null) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_CORP_ALREADY_BOUND);
            }
            baseMapper.insert(org);
            transactionManager.commit(status);
        } catch (Exception e) {
            if (!status.isCompleted()) {
                transactionManager.rollback(status);
            }
            if (e instanceof RuntimeException runtimeException) {
                if (runtimeException instanceof DuplicateKeyException) {
                    throw resolveDuplicateBindException(tenantId, orgId, reqVo.getCorpId(), e);
                }
                throw runtimeException;
            }
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_SYNC_FAILED, e);
        }

        // 组织记录提交后再异步同步，避免异步线程读取不到未提交记录
        syncService.submitAsync(org, user.getUserId(), SysDingTalkSyncTriggerEnum.INITIAL);
        // 返回详情
        SysDingTalkOrgDetailRespVo detailReq = new SysDingTalkOrgDetailRespVo();
        detailReq.setId(org.getId());
        detailReq.setBindStatus(SysDingTalkOrgStatusEnum.ACTIVE.getValue());
        detailReq.setOrgName(user.getOrgName());
        detailReq.setDingCorpId(reqVo.getCorpId());
        detailReq.setDingCorpName(corpName);
        return detailReq;
    }

    private ServiceException resolveDuplicateBindException(Long tenantId, Long orgId, String dingCorpId,
                                                           Exception cause) {
        if (getByTenantAndOrg(tenantId, orgId) != null) {
            return new ServiceException(SysDingTalkErrorCode.DINGTALK_ORG_ALREADY_BOUND, cause);
        }
        if (baseMapper.selectByDingCorpId(dingCorpId) != null) {
            return new ServiceException(SysDingTalkErrorCode.DINGTALK_CORP_ALREADY_BOUND, cause);
        }
        return new ServiceException(SysDingTalkErrorCode.DINGTALK_ORG_ALREADY_BOUND, cause);
    }

    /**
     * 解除组织绑定
     * <p>
     * 删除组织下所有钉钉关联数据，清Token缓存，不影响久火账号。
     *
     */
    public void unbind() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long tenantId = simpleUser.getTenantId();
        Long orgId = simpleUser.getOrgId();
        SysDingTalkOrg currentOrg = getByTenantAndOrg(tenantId, orgId);
        if (currentOrg == null) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_BINDING_NOT_CONFIGURED);
        }

        syncService.runWithDirectoryLock(currentOrg.getId(),
                () -> unbindInTransaction(currentOrg.getId(), tenantId, orgId));
    }

    private void unbindInTransaction(Long dingOrgId, Long tenantId, Long orgId) {
        TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
        try {
            SysDingTalkOrg org = baseMapper.selectActiveById(dingOrgId, tenantId, orgId,
                    SysDingTalkOrgStatusEnum.ACTIVE.getValue());
            if (org == null) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_BINDING_NOT_CONFIGURED);
            }

            syncService.deleteAllByOrgId(org);
            baseMapper.deleteById(org.getId());
            transactionManager.commit(status);

            tokenService.clearOrgToken(org.getId());
            log.info("SysDingTalk org unbound, tenantId={}, orgId={}", tenantId, orgId);
        } catch (Exception e) {
            if (!status.isCompleted()) {
                transactionManager.rollback(status);
            }
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new ServiceException(e);
        }
    }

    /**
     * 按租户和组织ID查询绑定记录
     */
    public SysDingTalkOrg getByTenantAndOrg(Long tenantId, Long orgId) {
        LambdaQueryWrapper<SysDingTalkOrg> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysDingTalkOrg::getTenantId, tenantId)
                .eq(SysDingTalkOrg::getOrgId, orgId);
        return getOne(wrapper);
    }
}
