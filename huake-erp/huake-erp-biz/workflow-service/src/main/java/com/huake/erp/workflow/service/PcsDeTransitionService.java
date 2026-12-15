package com.huake.erp.workflow.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.workflow.entity.PcsDeTransition;
import com.huake.erp.workflow.dao.PcsDeTransitionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 部署-节点路由(PcsDeTransition)表服务实现类
 *
 * @author wangkai
 * @since 2023-02-23
 */
@Service("pcsDeTransitionService")
public class PcsDeTransitionService extends ServiceImpl<PcsDeTransitionMapper, PcsDeTransition> {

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
        this.remove(new LambdaQueryWrapper<PcsDeTransition>().in(PcsDeTransition::getInstId, instIdList));
    }
}

