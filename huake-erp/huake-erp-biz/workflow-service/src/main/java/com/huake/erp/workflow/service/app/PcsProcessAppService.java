package com.huake.erp.workflow.service.app;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.service.SecurityUserInfoService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.service.PcsProcessService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * app端审批服务类
 *
 * @author heyangyang
 * @since 2025-01-07
 */
@Service
@Slf4j
public class PcsProcessAppService {
    @Resource
    private PcsHiExecutionService pcsHiExecutionService;
    @Resource
    private PcsProcessService pcsProcessService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SecurityUserInfoService securityUserInfoService;

    /**
     * 审批通过
     *
     * @param formId  表单id
     * @param comment 审批意见
     * @param code    审批结果
     */
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long formId, String comment, Integer code) {
        PcsHiExecution execution = getPcsHiExecution(formId);
        try {
            setSecurityUser(execution.getOrgId());
            pcsProcessService.approve(formId, comment, code);
        } catch (Exception e) {
            log.error("approve error, formId = {}, comment = {}, code = {}", formId, comment, code, e);
            throw new ServiceException(PcsErrorCode.E1035);
        } finally {
            HuakeSecurityContextHolder.clearContext();
        }
    }

    /**
     * 转交
     *
     * @param formId         表单id
     * @param transferUserId 转交人id
     * @param transferUser   转交人
     * @param code           转交结果
     */
    @Transactional
    public void transmit(Long formId, Long transferUserId, String transferUser, Integer code) {
        PcsHiExecution execution = getPcsHiExecution((formId));
        try {
            setSecurityUser(execution.getOrgId());
            pcsProcessService.transmit(formId, transferUserId, transferUser, code);
        } catch (Exception e) {
            throw new ServiceException(PcsErrorCode.E1036);
        } finally {
            HuakeSecurityContextHolder.clearContext();
        }
    }

    /**
     * 催办
     *
     * @param formId 表单id
     * @return 催办结果
     */
    @Transactional
    public BaseResult<Object> remind(Long formId) {
        PcsHiExecution execution = getPcsHiExecution((formId));
        try {
            setSecurityUser(execution.getOrgId());
            return pcsHiExecutionService.remind(formId);
        } catch (Exception e) {
            throw new ServiceException(PcsErrorCode.E1037);
        } finally {
            HuakeSecurityContextHolder.clearContext();
        }
    }

    /**
     * 获取审批信息
     *
     * @param formId 表单id
     * @return 审批信息
     */
    private PcsHiExecution getPcsHiExecution(Long formId) {
        PcsHiExecution execution = pcsHiExecutionService.getByFormId(formId);
        if (Objects.isNull(execution)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        return execution;
    }

    /**
     * 设置用户信息
     *
     * @param orgId 组织id
     */
    private void setSecurityUser(Long orgId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!Objects.equals(user.getOrgId(), orgId)) {
            Thread.currentThread().setName(CommonConstants.VIR_POOL_MAIL);
            SysUser sysUser = sysUserQueryService.selectOrgUserByOrgId(orgId, user.getUserId());
            if (Objects.isNull(sysUser)) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            List<SecurityUserInfo> userInfos = securityUserInfoService.getSecurityUserByUserIds(Collections.singleton(sysUser.getUserId()));
            if (CollUtil.isEmpty(userInfos)) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            user = userInfos.get(NumberConstants.ZERO);
        }
        // 上下文设置用户信息
        HuakeSecurityContextHolder.setContext(user);
    }
}
