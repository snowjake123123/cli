package com.huake.erp.workflow.util.process;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsHiEvent;
import com.huake.erp.model.workflow.enums.PcsBizEventEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsFormStateVo;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitFlowStateParam;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.service.PcsProcessService;
import com.huake.erp.workflow.service.PcsReConfigService;
import com.huake.erp.workflow.util.PcsTriggerUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 流程操作类
 *
 * @author wangkai
 * @since 2023-03-02
 */
@Component(value = "processOperation")
@Slf4j
public non-sealed class ProcessOperation extends ProcessOperationSuper<ProcessOperation> {

    @Resource
    private PcsProcessService processService;
    @Resource
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private PcsTriggerUtil pcsTriggerUtil;
    @Resource
    private PcsReConfigService pcsReConfigService;

    /**
     * 创建流程(发起流程)
     * 注意：参数bizFormData仅存储单层的常用类型数据，对于嵌套包含的自定义对象以及数组等不予存储
     * 支持的数据类型参考 FormDataUtil.FIELD_TYPES
     *
     * @return 流程状态
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer start() {
        PcsSubmitParam p = PARAMS.get();
        if (p == null) {
            throw new ServiceException(PcsErrorCode.E4200);
        }
        if (Objects.isNull(p.getModelId())) {
            throw new ServiceException(PcsErrorCode.E4201);
        }
        Integer flowState = PcsFlowStateEnum.EMPTY.getCode();
        log.info("[ProcessOperation.start] modelId={}, formId={}, autoAgree={}", p.getModelId(), p.getFormId(), p.isAutoAgreeIfNoApprove());
        if (p.getModelId() > 0L) {
            // 开启审核
            flowState = processService.start(p);
            if (Objects.nonNull(p.getFlowStateParam())) {
                p.getFlowStateParam().setFlowStateValue(flowState);
            }
        } else {
            // 未开启审核
            RecordTimeUtil.start("Process-callback");
            callback(p);
            RecordTimeUtil.stop();
        }
        // 更新业务表单状态
        if (Objects.nonNull(p.getFlowStateParam())) {
            RecordTimeUtil.start("Process-updateState");
            updateState(p.isAutoUpdateBizFormFlowState(), p.getFlowStateParam());
            RecordTimeUtil.stop();
        }
        PARAMS.remove();
        return flowState;
    }

    /**
     * 单据未开启审核时，执行审核通过触发器
     *
     * @param p 流程提交参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void callback(PcsSubmitParam p) {
        int eventSize = p.getEventList() == null ? 0 : p.getEventList().size();
        log.info("[ProcessOperation.callback] 走callback自动通过! formId={}, autoAgree={}, eventListSize={}",
                p.getFormId(), p.isAutoAgreeIfNoApprove(), eventSize);
        if (p.isAutoAgreeIfNoApprove() && CollUtil.isNotEmpty(p.getEventList())) {
            // 无需审核触发器
            List<PcsHiEvent> triggers = p.getEventList().stream().filter(t ->
                    Objects.equals(t.getType(), PcsBizEventEnum.TRIGGER.getCode())
                            && Objects.equals(t.getTriggerType(), PcsHiTriggerEnum.AGREE.getCode())
            ).toList();
            // 执行触发器
            for (PcsHiEvent trigger : triggers) {
                pcsTriggerUtil.executeTrigger(trigger, p.getFormId());
            }
        }
    }

    /**
     * 更新业务表单流程状态
     *
     * @param autoUpdateBizFormFlowState 是否自动更新业务表单的流程状态
     * @param flowStateParam             业务表参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateState(boolean autoUpdateBizFormFlowState, PcsSubmitFlowStateParam flowStateParam) {
        if (!autoUpdateBizFormFlowState) {
            return;
        }
        if (Objects.isNull(flowStateParam)) {
            throw new ServiceException(PcsErrorCode.E4202);
        }
        // 更新业务表单状态
        hiExecutionService.getBaseMapper().updateBizFlowState(flowStateParam);
    }

    /**
     * 获取业务表单的流程状态，如需在SQL中联合查询，用业务表单ID 与 pcs_hi_execution.form_id 关联查询
     * 示例：
     * select ...
     * from 业务表 as biz
     * left join pcs_hi_execution as h_e
     * on biz.id = h_e.form_id
     *
     * @param formIdList 业务表单ID集合
     * @return 业务表单ID: 流程状态枚举
     */
    public List<PcsFormStateVo> getFormStates(List<Long> formIdList) {
        if (CollUtil.isEmpty(formIdList)) {
            return Lists.newArrayList();
        }
        List<PcsFormStateVo> formStateVoList = hiExecutionService.listFormState(formIdList);
        List<Long> existsFormIdList = formStateVoList.stream().map(PcsFormStateVo::getFormId)
                .toList();
        List<Long> notExistsList = formIdList.stream().filter(formId -> !existsFormIdList.contains(formId))
                .toList();
        formStateVoList.forEach(fs -> fs.setFlowStateTxt(PcsFlowStateEnum.getByCode(fs.getFlowState()).getDesc()));
        notExistsList.forEach(id -> {
            PcsFormStateVo fs = new PcsFormStateVo();
            fs.setFormId(id);
            fs.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
            fs.setFlowStateTxt(PcsFlowStateEnum.NONE_COMMIT.getDesc());
            formStateVoList.add(fs);
        });
        return formStateVoList;
    }

    /**
     * 弃用流程：将审核驳回的流程改为未提交
     *
     * @param formId 表单ID
     * @return 操作结果 true-成功 false-失败
     */
    public BaseResult<Object> disable(Long formId) {
        return hiExecutionService.disable(formId);
    }

    /**
     * 撤回流程：将流程撤回
     *
     * @param formId 表单Id
     */
    public void backEnd(Long formId) {
        hiExecutionService.insertBackend(formId);
    }

    /**
     * 取消提交
     *
     * @param formId 业务表单ID
     * @return 取消结果 true-成功 false-失败
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long formId) {
        return hiExecutionService.cancel(formId);
    }

    /**
     * 批量-取消提交
     *
     * @param formIds 业务表单集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchCancel(List<Long> formIds) {
        log.info("batchCancel formIds = {}", formIds);
        if (CollUtil.isEmpty(formIds)) {
            return;
        }
        formIds.forEach(formId -> {
            BaseResult<Object> result = hiExecutionService.cancel(formId);
            if (!result.isSuccess()) {
                log.error("batchCancel unSuccess! formId = {}", formId);
            }
        });
    }

    /**
     * 获取业务表单的流程状态 业务单据id, 流程状态
     *
     * @param ids 业务表单ID集合
     * @return 业务单据id, 流程状态
     */
    public Map<Long, Integer> getFlowStateMap(List<Long> ids) {
        List<PcsFormStateVo> pcsFormStateVos = getFormStates(ids);
        return pcsFormStateVos.stream().collect(Collectors.toMap(PcsFormStateVo::getFormId,
                PcsFormStateVo::getFlowState));
    }

    /**
     * 校验是否可以提交
     *
     * @param formId 单据id
     * @return true 可提交 false不可提交
     */
    public boolean checkIsSubmit(Long formId) {
        //校验流程中的和结束流程的不可重复提交
        // 未提交、审批驳回状态可以重新提交
        Map<Long, Integer> flowStateMap =
                getFlowStateMap(CollUtil.newArrayList(formId));
        Integer flowState = flowStateMap.get(formId);
        return PcsFlowStateEnum.canResubmit(flowState);
    }

    /**
     * 判断业务表单是否仍存在会拦截重新提交流程登记的有效历史流程实例。
     *
     * <p>与流程登记入口的存在性校验（审核中、审核通过、审批拒绝且未停用）同口径，
     * 供业务侧重置单据为未提交前确认流程侧已收口，避免单据与流程状态脱节。</p>
     *
     * @param formId 单据id
     * @return true 存在拦截重新提交的有效流程
     */
    public boolean existsActiveExecution(Long formId) {
        return hiExecutionService.exists(formId);
    }


    /**
     * @param formId 业务表单ID
     * @return 校验单据是否可被修改
     */
    public BaseResult<Object> checkProcessStatusIsCanBeEdit(Long formId) {
        // 未提交、审批驳回状态可以编辑
        Integer status = getFlowStateMap(CollUtil.toList(formId)).get(formId);
        if (!PcsFlowStateEnum.canResubmit(status)) {
            return BaseResult.ofFail(CommonErrorCode.FORBID_EDIT);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * @param idList 业务表单ID集合
     * @return 校验这些单据是否可被删除
     */
    public BaseResult<Object> checkProcessStatusIsCanBeDel(List<Long> idList) {
        // 过滤已提交数据
        List<PcsFormStateVo> pcsFormStateVos = getFormStates(idList).stream().filter(pfs ->
                        !Objects.equals(pfs.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode()))
                .toList();
        //已提交数据不为空，存在已提交数据不可删除
        if (CollUtil.isNotEmpty(pcsFormStateVos)) {
            return BaseResult.ofFail(CommonErrorCode.FORBID_DEL);
        }
        return BaseResult.ofSuccess();
    }
}
