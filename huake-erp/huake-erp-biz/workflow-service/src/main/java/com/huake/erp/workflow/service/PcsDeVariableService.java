package com.huake.erp.workflow.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.workflow.entity.PcsDeVariable;
import com.huake.erp.workflow.dao.PcsDeVariableMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 部署-路由变量 表服务实现类
 *
 * @author wangkai
 * @since 2023-02-23
 */
@Service("pcsDeVariableService")
public class PcsDeVariableService extends ServiceImpl<PcsDeVariableMapper, PcsDeVariable> {


    /**
     * 查询指定实例的所有路由条件
     *
     * @param instId   流程实例ID
     * @return 路由变量集合
     */
    public List<PcsDeVariable> listForAllTransitions(Long instId) {
        return baseMapper.listForAllTransitions(instId);
    }

    /**
     * 查询指定路由的条件
     *
     * @param instId   流程实例ID
     * @param sourceId 源节点ID
     * @param targetId 目标节点ID
     * @return 路由变量集合
     */
    public List<PcsDeVariable> listForTransition(Long instId, Long sourceId, Long targetId) {
        return baseMapper.listForTransition(instId, sourceId, targetId);
    }

    /**
     * 删除实例下所有
     *
     * @param instIdList 流程实例ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByInst(List<Long> instIdList) {
        if (CollUtil.isEmpty(instIdList)) {
            return;
        }
        this.remove(new LambdaQueryWrapper<PcsDeVariable>().in(PcsDeVariable::getInstId, instIdList));
    }
}

