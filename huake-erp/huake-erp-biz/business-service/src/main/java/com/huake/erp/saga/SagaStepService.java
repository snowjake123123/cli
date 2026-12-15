package com.huake.erp.saga;

import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.saga.dao.SagaStepMapper;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaStepStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Saga 步骤服务。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class SagaStepService extends ServiceImpl<SagaStepMapper, SagaStep> {

    /**
     * 获取一个 Saga 的所有步骤。
     *
     * @param sagaInstanceId Saga 实例 ID
     * @return 统一按阶段与步骤号排序的步骤
     */
    public List<SagaStep> listBySagaInstanceId(Long sagaInstanceId) {
        return baseMapper.selectBySagaInstanceId(sagaInstanceId);
    }

    /**
     * 读取指定正向步骤，供完成处理器判断后续远程报文是否已经固化。
     *
     * @param sagaInstanceId Saga 实例 ID
     * @param stepNo 步骤号
     * @return 步骤；不存在返回 null
     */
    public SagaStep getForwardStep(Long sagaInstanceId, Integer stepNo) {
        return baseMapper.selectByStepNo(sagaInstanceId, stepNo, 1);
    }

    /**
     * 读取本地步骤依赖的已成功前置步骤。
     *
     * @param step 当前本地步骤
     * @return 已成功且结果已落库的前置步骤
     */
    public SagaStep requireSucceededDependency(SagaStep step) {
        SagaStep dependency = step == null || step.getDependsOnStepId() == null
                ? null : baseMapper.selectById(step.getDependsOnStepId());
        if (dependency == null || !SagaStepStatusEnum.SUCCEEDED.getValue().equals(dependency.getStepStatus())) {
            throw new IllegalStateException("Saga 前置步骤缺失或尚未成功，stepId="
                    + (step == null ? null : step.getId()));
        }
        return dependency;
    }

    /**
     * 在当前本地步骤事务内固化后续远程步骤的完整请求。
     *
     * <p>目标步骤的 operationId 必须已经登记且与请求一致；同一目标只允许首次绑定，防止恢复时
     * 重新组装报文覆盖原始请求。</p>
     *
     * @param sagaInstanceId Saga 实例 ID
     * @param stepNo 目标远程步骤号
     * @param actionType 参与服务动作类型
     * @param request 完整远程请求
     */
    public void bindRemoteRequest(Long sagaInstanceId, Integer stepNo, Integer actionType,
                                  Object request) {
        SagaStep target = baseMapper.selectByStepNo(sagaInstanceId, stepNo, 1);
        String payload = request == null ? null : JSON.toJSONString(request);
        JSONObject requestObject = payload == null ? null : JSON.parseObject(payload);
        String operationId = requestObject == null ? null : requestObject.getString("operationId");
        if (target == null || operationId == null
                || !Objects.equals(target.getOperationId(), operationId)
                || !Objects.equals(target.getActionType(), actionType)) {
            throw new IllegalStateException("Saga 后续远程步骤定义不一致，sagaId=" + sagaInstanceId
                    + "，stepNo=" + stepNo);
        }
        target.setRequestPayload(payload);
        target.setRequestDigest(DigestUtil.sha256Hex(payload));
        target.setEffectiveAt(requestObject.getObject("effectiveAt", LocalDateTime.class));
        target.setUpdateTime(LocalDateTime.now());
        int rows = baseMapper.bindRemoteRequest(target);
        if (rows != 1) {
            throw new IllegalStateException("Saga 后续远程请求已绑定或状态变化，sagaId=" + sagaInstanceId
                    + "，stepNo=" + stepNo);
        }
        log.info("Saga 后续远程请求已固化，sagaId={}，stepNo={}，operationId={}",
                sagaInstanceId, stepNo, operationId);
    }
}
