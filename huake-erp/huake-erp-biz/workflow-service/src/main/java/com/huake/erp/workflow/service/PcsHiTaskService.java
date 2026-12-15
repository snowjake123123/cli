package com.huake.erp.workflow.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.workflow.entity.PcsHiTask;
import com.huake.erp.model.workflow.entity.PcsRuTask;
import com.huake.erp.model.workflow.vo.dto.PcsTaskVo;
import com.huake.erp.workflow.dao.PcsHiTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 历史-流程节点执行实例(PcsHiExecution)表服务实现类
 *
 * @author wangkai
 * @since 2023-02-23
 */
@Service("pcsHiTaskService")
public class PcsHiTaskService extends ServiceImpl<PcsHiTaskMapper, PcsHiTask> {


    /**
     * 保存历史节点
     *
     * @param ruTask 运行时节点
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(PcsRuTask ruTask) {
        PcsHiTask hiTask = BeanUtil.copyProperties(ruTask, PcsHiTask.class);
        this.baseMapper.insert(hiTask);
    }


    /**
     * 实时待办转历史
     *
     * @param ruTaskList 实时待办节点集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(List<PcsRuTask> ruTaskList) {
        List<PcsHiTask> hiTaskList = BeanUtil.copyToList(ruTaskList, PcsHiTask.class);
        this.saveBatch(hiTaskList);
    }


    /**
     * 查询当前流程所有节点-含bpmnId
     *
     * @param executionId 流程执行实例ID
     * @return 节点集合
     */
    public List<PcsTaskVo> getAllTasksWithBpmnId(Long executionId) {
        return baseMapper.getAllTasksWithBpmnId(executionId);
    }
}

