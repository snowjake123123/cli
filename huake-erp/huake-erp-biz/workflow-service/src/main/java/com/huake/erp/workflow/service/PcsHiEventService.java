package com.huake.erp.workflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.workflow.entity.PcsHiEvent;
import com.huake.erp.model.workflow.enums.PcsBizEventEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.workflow.dao.PcsHiEventMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;

/**
 * 流程业务事件接口配置
 *
 * @author wangkai
 * @since 2023-07-05
 */
@Slf4j
@Service
public class PcsHiEventService extends ServiceImpl<PcsHiEventMapper, PcsHiEvent> {

    /**
     * 查询流程的内置触发器
     *
     * @param executionId 流程执行实例ID
     * @return 配置数据
     */
    public List<PcsHiEvent> listTriggerForExecution(Long executionId, PcsHiTriggerEnum type) {
        Integer typeCode = Objects.isNull(type) ? 0 : type.getCode();
        return baseMapper.selectList(
                new LambdaQueryWrapper<PcsHiEvent>()
                        .eq(PcsHiEvent::getExecutionId, executionId)
                        .eq(PcsHiEvent::getType, PcsBizEventEnum.TRIGGER.getCode())
                        .eq(Objects.nonNull(type), PcsHiEvent::getTriggerType, typeCode));
    }

    /**
     * 查询流程的内置拦截器
     *
     * @param executionId 流程执行实例ID
     * @return 配置数据
     */
    public List<PcsHiEvent> listInterceptorForExecution(Long executionId) {
        return baseMapper.selectList(
                new LambdaQueryWrapper<PcsHiEvent>()
                        .eq(PcsHiEvent::getExecutionId, executionId)
                        .eq(PcsHiEvent::getType, PcsBizEventEnum.INTERCEPTOR.getCode()));
    }

    /**
     * 添加
     *
     * @param event 内置事件
     */
    public void insert(PcsHiEvent event) {
        baseMapper.insert(event);
    }

    /**
     * 删除
     *
     * @param executionIdList 流程执行实例id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteForExecution(List<Long> executionIdList) {
        if (CollectionUtils.isEmpty(executionIdList)) {
            return;
        }
        baseMapper.delete(
                new LambdaQueryWrapper<PcsHiEvent>()
                        .in(PcsHiEvent::getExecutionId, executionIdList));
    }

}
