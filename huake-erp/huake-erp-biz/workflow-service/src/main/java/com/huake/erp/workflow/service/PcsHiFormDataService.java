package com.huake.erp.workflow.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.workflow.entity.PcsDeVariable;
import com.huake.erp.model.workflow.entity.PcsHiFormData;
import com.huake.erp.workflow.dao.PcsHiFormDataMapper;
import com.huake.erp.workflow.util.FormDataUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * @author wangkai
 * @since 2023-03-06
 */
@Service
public class PcsHiFormDataService extends ServiceImpl<PcsHiFormDataMapper, PcsHiFormData> {

    @Resource
    private PcsDeVariableService pcsDeVariableService;

    /**
     * 添加表单数据
     *
     * @param instId      实例ID
     * @param executionId 运行实例ID
     * @param bizFormData 表单数据
     */
    @Transactional(rollbackFor = Exception.class)
    public <T> void insert(Long instId, Long executionId, T bizFormData) {
        if (Objects.isNull(bizFormData)) {
            return;
        }
        /*
         * 2024-10-26, 新增逻辑：仅保存需要使用的变量的表单数据，降低无效数据留存
         * 1.查询流程实例的所有路由变量
         * 2.在转化表单数据时，过滤不在路由变量中的数据，仅保存被路由变量使用的表单数据
         */
        // 查询流程实例的所有路由变量
        List<PcsDeVariable> variableList = pcsDeVariableService.listForAllTransitions(instId);
        // 根据变量名称去重
        List<String> variables = variableList.stream().map(PcsDeVariable::getVariable).distinct().toList();
        if (CollUtil.isEmpty(variables)) {
            // 流程实例不存在路由变量时，不用解析表单数据
            return;
        }
        List<PcsHiFormData> list = FormDataUtil.convert(instId, executionId, bizFormData, variables);
        if (CollUtil.isNotEmpty(list)) {
            this.saveBatch(list);
        }
    }

    /**
     * 根据流程运行实例ID查询表单数据
     *
     * @param executionId 流程执行实例ID
     * @return 表单数据
     */
    public List<PcsHiFormData> getByExecutionId(Long executionId) {
        return baseMapper.selectList(new LambdaQueryWrapper<PcsHiFormData>()
                .eq(PcsHiFormData::getExecutionId, executionId));
    }
}
