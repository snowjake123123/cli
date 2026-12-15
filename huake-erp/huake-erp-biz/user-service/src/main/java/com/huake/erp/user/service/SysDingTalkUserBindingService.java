package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.SysDingTalkErrorCode;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.dao.SysDingTalkMemberMapper;
import com.huake.erp.user.dao.SysDingTalkOrgMapper;
import com.huake.erp.user.dao.SysDingTalkUserBindingMapper;
import com.huake.erp.user.entity.SysDingTalkMember;
import com.huake.erp.user.entity.SysDingTalkOrg;
import com.huake.erp.user.entity.SysDingTalkUserBinding;
import com.huake.erp.user.enums.SysDingTalkOrgStatusEnum;
import com.huake.erp.user.enums.SysDingTalkSyncTriggerEnum;
import com.huake.erp.user.enums.SysDingTalkUserBindingSourceEnum;
import com.huake.erp.user.vo.req.SysDingTalkMemberPageReqVo;
import com.huake.erp.user.vo.req.SysDingTalkUserBindingReqVo;
import com.huake.erp.user.vo.resp.SysDingTalkMemberPageRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 钉钉用户绑定服务
 * <p>
 * 成员分页查询、绑定冲突校验、批量绑定和幂等解绑。
 *
 * @author lwk
 * @since 2026-07-22
 */
@Slf4j
@Service
public class SysDingTalkUserBindingService extends ServiceImpl<SysDingTalkUserBindingMapper, SysDingTalkUserBinding> {

    @Resource
    private SysDingTalkMemberMapper memberMapper;
    @Resource
    private SysDingTalkOrgMapper orgMapper;
    @Resource
    private SysDingTalkDirectorySyncService syncService;
    @Resource
    private SysDingTalkOrgService orgService;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private DefaultTransactionDefinition transactionDefinition;

    /**
     * 手动触发同步（管理端调用，从SecurityUtil获取租户上下文校验绑定状态）
     *
     */
    public void syncManual() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long tenantId = simpleUser.getTenantId();
        Long orgId = simpleUser.getOrgId();
        SysDingTalkOrg org = orgService.getByTenantAndOrg(tenantId, orgId);
        if (org == null || org.getBindStatus() == null
                || org.getBindStatus() != SysDingTalkOrgStatusEnum.ACTIVE.getValue()) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_BINDING_NOT_ACTIVE);
        }
        syncService.submitAsync(org, simpleUser.getUserId(), SysDingTalkSyncTriggerEnum.MANUAL);
    }

    /**
     * 分页查询成员（含绑定状态和久火用户信息）
     * 手机号脱敏在SQL层面完成，无需Java层循环处理
     */
    public Page<SysDingTalkMemberPageRespVo> memberPage(SysDingTalkMemberPageReqVo reqVo) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        reqVo.setOrgId(orgId);
        if (CollUtil.isNotEmpty(reqVo.getBindingStatus())) {
            if (reqVo.getBindingStatus().containsAll(Lists.newArrayList(1, 2))) {
                reqVo.setBindingStatus(null);
            }
        }
        Page<SysDingTalkMemberPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return memberMapper.selectMemberPage(page, reqVo);
    }

    /**
     * 绑定钉钉成员到久火用户
     */
    public void bind(SysDingTalkUserBindingReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long tenantId = simpleUser.getTenantId();
        Long orgId = simpleUser.getOrgId();
        Long operatorId = simpleUser.getUserId();
        SysDingTalkOrg currentOrg = getActiveOrg(tenantId, orgId);
        syncService.runWithDirectoryLock(currentOrg.getId(),
                () -> bindInTransaction(reqVo, currentOrg.getId(), tenantId, orgId, operatorId));
    }

    private void bindInTransaction(SysDingTalkUserBindingReqVo reqVo, Long dingOrgId, Long tenantId, Long orgId,
                                   Long operatorId) {
        TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
        try {
            SysDingTalkOrg org = orgMapper.selectActiveById(dingOrgId, tenantId, orgId,
                    SysDingTalkOrgStatusEnum.ACTIVE.getValue());
            if (org == null) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_BINDING_NOT_ACTIVE);
            }

            SysDingTalkMember member = memberMapper.selectByIdInScope(
                    reqVo.getMemberId(), tenantId, orgId, org.getId());
            if (member == null) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_MEMBER_NOT_FOUND);
            }

            Long accountId = baseMapper.selectActiveAccountId(tenantId, orgId, reqVo.getUserId());
            if (accountId == null) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            if (baseMapper.countConflict(tenantId, orgId, org.getId(), reqVo.getMemberId(),
                    reqVo.getUserId()) > 0) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_USER_BINDING_CONFLICT);
            }

            Date now = new Date();
            SysDingTalkUserBinding binding = new SysDingTalkUserBinding();
            binding.setId(IdWorker.getId());
            binding.setTenantId(tenantId);
            binding.setDingOrgId(member.getDingOrgId());
            binding.setMemberId(reqVo.getMemberId());
            binding.setDingUserId(member.getDingUserId());
            binding.setUnionId(member.getUnionId());
            binding.setAccountId(accountId);
            binding.setUserId(reqVo.getUserId());
            binding.setBindingSource(SysDingTalkUserBindingSourceEnum.ADMIN_MANUAL.getValue());
            binding.setBindBy(operatorId);
            binding.setBindTime(now);
            binding.setOrgId(orgId);
            binding.setCreateBy(operatorId);
            binding.setCreateTime(now);
            binding.setUpdateBy(operatorId);
            binding.setUpdateTime(now);
            this.save(binding);
            memberMapper.updateTimeByIdsInScope(tenantId, orgId, org.getId(), List.of(member.getId()), now, operatorId);
            transactionManager.commit(status);
        } catch (DuplicateKeyException e) {
            if (!status.isCompleted()) {
                transactionManager.rollback(status);
            }
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_USER_BINDING_CONFLICT, e);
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
     * 解绑（幂等）
     */
    public void unbind(List<Long> bindIds) {
        if (CollUtil.isEmpty(bindIds)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        SysDingTalkOrg currentOrg = getActiveOrg(simpleUser.getTenantId(), simpleUser.getOrgId());
        syncService.runWithDirectoryLock(currentOrg.getId(), () -> unbindInTransaction(
                bindIds, currentOrg.getId(), simpleUser.getTenantId(), simpleUser.getOrgId(),
                simpleUser.getUserId()));
    }

    private void unbindInTransaction(List<Long> bindIds, Long dingOrgId, Long tenantId, Long orgId,
                                     Long operatorId) {
        TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
        try {
            SysDingTalkOrg org = orgMapper.selectActiveById(dingOrgId, tenantId, orgId,
                    SysDingTalkOrgStatusEnum.ACTIVE.getValue());
            if (org == null) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_BINDING_NOT_ACTIVE);
            }
            List<Long> distinctIds = bindIds.stream().distinct().toList();
            List<SysDingTalkUserBinding> userBindings = baseMapper.selectByIdsInScope(
                    tenantId, orgId, org.getId(), distinctIds);
            if (CollUtil.isEmpty(userBindings) || distinctIds.size() != userBindings.size()) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_MEMBER_NOT_FOUND);
            }
            List<Long> memberIds = userBindings.stream()
                    .map(SysDingTalkUserBinding::getMemberId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
            if (CollUtil.isEmpty(memberIds)) {
                throw new ServiceException(SysDingTalkErrorCode.DINGTALK_MEMBER_NOT_FOUND);
            }
            Date now = new Date();
            baseMapper.deleteByIdsInScope(tenantId, orgId, org.getId(), distinctIds);
            memberMapper.updateTimeByIdsInScope(tenantId, orgId, org.getId(), memberIds, now, operatorId);
            transactionManager.commit(status);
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

    private SysDingTalkOrg getActiveOrg(Long tenantId, Long orgId) {
        SysDingTalkOrg currentOrg = orgService.getByTenantAndOrg(tenantId, orgId);
        if (currentOrg == null || !Objects.equals(currentOrg.getBindStatus(),
                SysDingTalkOrgStatusEnum.ACTIVE.getValue())) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_BINDING_NOT_ACTIVE);
        }
        return currentOrg;
    }

    /**
     * 动态漏斗-钉钉用户姓名
     */
    public Page<DownListVo> funnelDingTalkName(SysDingTalkMemberPageReqVo reqVo) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        reqVo.setOrgId(orgId);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return memberMapper.funnelDingTalkName(page, reqVo);
    }

    /**
     * 动态漏斗-久火用户姓名
     */
    public Page<DownListVo> funnelErpUserName(SysDingTalkMemberPageReqVo reqVo) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        reqVo.setOrgId(orgId);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return memberMapper.funnelErpUserName(page, reqVo);
    }
}
