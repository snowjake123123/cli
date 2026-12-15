package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.dao.SysTrialApplyMapper;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.entity.SysTrialApply;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.AccountSourceEnum;
import com.huake.erp.user.enums.ApplyAuditStatusEnum;
import com.huake.erp.user.enums.EmployeesNumEnum;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
import com.huake.erp.user.vo.resp.SysTrialExpireUserVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SysTrialApplyService extends ServiceImpl<SysTrialApplyMapper, SysTrialApply> {

    @Resource
    private SysAccountService accountService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysUserMapper sysUserMapper;

    /**
     * 创建试用申请
     */
    @Transactional
    public BaseResult<Object> insertTrialApply(SysTrialApply sysTrialApply) {
        // 获取与手机号/邮箱 + 版本的一样的申请
        List<Integer> auditStatus = Lists.newArrayList(ApplyAuditStatusEnum.PENDING.getValue());
        List<SysTrialApply> applyList = getAppliesByPhoneOrMail(sysTrialApply.getPhone(), sysTrialApply.getEmail(), sysTrialApply.getPvId(), auditStatus);
        if (CollUtil.isNotEmpty(applyList)) {
            for (SysTrialApply apply : applyList) {
                if (Objects.equals(apply.getAuditStatus(), ApplyAuditStatusEnum.PENDING.getValue())) {
                    return BaseResult.ofFail(UserErrorCode.TRIAL_APPLY_IS_EXIST);
                }
            }
        }
        // 判断账号是否已存在
        BaseResult<Object> checkResult = checkRepeatUser(sysTrialApply);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        // 保存试用申请
        sysTrialApply.setAuditStatus(ApplyAuditStatusEnum.PENDING.getValue());
        sysTrialApply.setCreateTime(new Date());
        baseMapper.insertApply(sysTrialApply);
        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> checkRepeatUser(SysTrialApply sysTrialApply) {
        // 创建试用账号
        SysAccount sysAccount = accountService.getByPhoneOrEmail(sysTrialApply.getPhone(), sysTrialApply.getEmail());
        if (Objects.nonNull(sysAccount)) {
            if (sysAccount.getAccountSource().equals(AccountSourceEnum.REGISTER.getValue())) {
                return BaseResult.ofFail(UserErrorCode.ACCOUNT_EXIST);
            }
            Long accountId = sysAccount.getAccountId();
            List<SysTenantOrgVo> tenantOrgByAccountId = sysUserService.getTenantByAccountId(accountId);
            if (CollUtil.isEmpty(tenantOrgByAccountId)) {
                return BaseResult.ofSuccess();
            }
            Set<Long> allTenantId = tenantOrgByAccountId.stream()
                    .map(SysTenantOrgVo::getTenantId).collect(Collectors.toSet());
            boolean isDefaultTrialTenant = allTenantId.stream().anyMatch(a -> {
                if (EmployeesNumEnum.checkTenantId(a)) {
                    EmployeesNumEnum employeesNumEnum = EmployeesNumEnum.getByTenantId(a);
                    return employeesNumEnum.getPvId().equals(sysTrialApply.getPvId());
                }
                return false;
            });
            if (isDefaultTrialTenant) {
                return BaseResult.ofFail(UserErrorCode.ACCOUNT_EXIST);
            }
            boolean existsRegisterUser = allTenantId.stream().noneMatch(EmployeesNumEnum::checkTenantId);
            if (existsRegisterUser) {
                return BaseResult.ofFail(UserErrorCode.ACCOUNT_EXIST);
            }
        }
        return BaseResult.ofSuccess();
    }


    public List<SysTrialApply> getAppliesByPhoneOrMail(String phone, String email, Long pvId, List<Integer> auditStatus) {
        return baseMapper.getAppliesByPhoneOrMail(phone, email, pvId, auditStatus);
    }

    public SysTrialApply getApplyByUserId(Long userId) {
        return baseMapper.getApplyByUserId(userId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void handleExpire() {
        List<SysTrialExpireUserVo> expireApplies = baseMapper.getExpireApplies();
        if (CollUtil.isEmpty(expireApplies)) {
            return;
        }
        // 修改申请的过期状态
        List<Long> applyIds = expireApplies.stream().map(SysTrialExpireUserVo::getId).collect(Collectors.toList());
        baseMapper.updateExpireStatus(applyIds);
        List<Long> userIds = expireApplies.stream().map(SysTrialExpireUserVo::getUserId).collect(Collectors.toList());
        // 获取用户信息
        List<SysUser> sysUsers = sysUserMapper.getUserByIds(userIds);
        // 禁用用户
        sysUserService.disableUser(userIds);
        // 移除用户的认证信息
        userIds.forEach(SecurityUtil::removeUserAuth);
        List<Long> accountIds = sysUsers.stream().map(SysUser::getAccountId).distinct().collect(Collectors.toList());
        // 查询账号是否还有启用的用户
        // 禁用账号
        List<Long> allEnableAccountIds = accountService.getEnableUserAccountIds(accountIds);
        List<Long> disableAccountIds = new ArrayList<>(accountIds);
        if (CollUtil.isNotEmpty(allEnableAccountIds)) {
            disableAccountIds = accountIds.stream().filter(a -> !allEnableAccountIds.contains(a)).collect(Collectors.toList());
        }
        if (CollUtil.isNotEmpty(disableAccountIds)) {
            accountService.updateStatus(disableAccountIds, EnableDisableEnum.DISABLE.getValue());
        }
    }
}
