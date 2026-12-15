package com.huake.erp.workflow.service.app;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.resp.PcsMyApplyListResp;
import com.huake.erp.model.workflow.vo.resp.PcsOperationVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.workflow.dao.app.PcsHiExecutionAppMapper;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * app端流程信息处理
 *
 * @author heyangyang
 * @since 2025-01-09
 */
@Service
public class PcsHiExecutionAppService extends ServiceImpl<PcsHiExecutionAppMapper, PcsHiExecution> {

    @Resource
    private PcsHiExecutionService pcsHiExecutionService;

    public BaseResult<PcsOperationVo> getOperationForUser(Long formId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PcsOperationVo operationVo = baseMapper.getOperation(formId, user.getUserId());
        operationVo.setCancelable(1);
        PcsHiExecution execution = pcsHiExecutionService.getByFormId(formId);
        pcsHiExecutionService.setReason(execution, operationVo);

        // 设置提示信息
        pcsHiExecutionService.setPrompt(operationVo);
        if (Objects.isNull(execution)
                || !Objects.equals(execution.getUserId(), user.getUserId())
                || PcsFlowStateEnum.getByCode(execution.getFlowState()) != PcsFlowStateEnum.PENDING) {
            operationVo.setCancelable(0);
            return BaseResult.ofSuccess(operationVo);
        }

        return BaseResult.ofSuccess(operationVo);
    }

    /**
     * 获取流程详情
     *
     * @param formId 表单id
     * @return 流程详情
     */
    public BaseResult<PcsMyApplyListResp> detail(Long formId) {
        PcsMyApplyListResp applyListResp = baseMapper.getByFormId(formId);
        if (Objects.isNull(applyListResp)) {
            return BaseResult.ofFail(AdminErrorCode.PROCESS_DOES_NOT_EXIST);
        }
        applyListResp.setFlowStateText(PcsFlowStateEnum.getByCode(applyListResp.getFlowState()).getDesc());
        // 单据类型按类型名称展示，避免项目方案等把业务标题显示在单据类型上
        applyListResp.setBillName(pcsHiExecutionService.resolveBillName(applyListResp.getBillType(),
                applyListResp.getBillName(), UserLocaleContextHolder.getLocale()));
        return BaseResult.ofSuccess(applyListResp);
    }
}
