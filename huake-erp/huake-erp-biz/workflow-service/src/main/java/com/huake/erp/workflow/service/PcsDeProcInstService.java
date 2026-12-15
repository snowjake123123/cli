package com.huake.erp.workflow.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.workflow.entity.PcsDeProcInst;
import com.huake.erp.model.workflow.entity.PcsDeProcInstBpmn;
import com.huake.erp.model.workflow.vo.dto.PcsDeProcInstVo;
import com.huake.erp.model.workflow.vo.dto.PcsReModelVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.workflow.dao.PcsDeProcInstBpmnMapper;
import com.huake.erp.workflow.dao.PcsDeProcInstMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * @author wangkai
 * @since 2023-02-23
 */
@Service("pcsDeProcInstService")
public class PcsDeProcInstService extends ServiceImpl<PcsDeProcInstMapper, PcsDeProcInst> {

    @Resource
    private PcsDeProcInstBpmnMapper pcsDeProcInstBpmnMapper;
    @Resource
    private PcsDeVariableService deVariableService;
    @Resource
    private PcsDeTransitionService deTransitionService;
    @Resource
    private PcsDeTaskService deTaskService;

    /**
     * 新增
     *
     * @param model 流程模型
     * @return 流程实例
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsDeProcInstVo insert(PcsReModelVo model) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PcsDeProcInst inst = new PcsDeProcInst();
        inst.setModelId(model.getId());
        inst.setVersion(model.getVersion());
        inst.setName(model.getName());
        inst.setDescription(model.getDescription());
        inst.setCreateBy(user.getUserId());
        inst.setCreateTime(new Date());
        inst.setIsEnabled(true);
        inst.setAgreeTrigger(model.getAgreeTrigger());
        inst.setRejectTrigger(model.getRejectTrigger());
        inst.setReturnTrigger(model.getReturnTrigger());
        inst.setCancelTrigger(model.getCancelTrigger());
        inst.setOrgId(user.getOrgId());
        baseMapper.insert(inst);

        PcsDeProcInstBpmn instBpmn = new PcsDeProcInstBpmn();
        instBpmn.setInstId(inst.getId());
        instBpmn.setBpmn(model.getBpmn());
        pcsDeProcInstBpmnMapper.insert(instBpmn);

        PcsDeProcInstVo instVo = BeanUtil.copyProperties(inst, PcsDeProcInstVo.class);
        instVo.setBpmn(model.getBpmn());
        return instVo;
    }

    /**
     * 停用流程模型下的所有部署
     *
     * @param modelId 模型ID
     */
    public void disabledHistory(Long modelId) {
        if (Objects.isNull(modelId)) {
            return;
        }
        this.update(new LambdaUpdateWrapper<PcsDeProcInst>()
                .eq(PcsDeProcInst::getModelId, modelId)
                .eq(PcsDeProcInst::getIsEnabled, true)
                .set(PcsDeProcInst::getIsEnabled, false));
    }

    /**
     * 查询流程实例（含BPMN）
     *
     * @param id 实例ID
     * @return 对象
     */
    public PcsDeProcInstVo getWithBpmn(Long id) {
        return baseMapper.getWithBpmn(id);
    }

    /**
     * 删除流程模型下没有执行过的部署
     *
     * @param modelIdList 流程模型id
     * @return 操作数量
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteForModel(List<Long> modelIdList) {
        if (CollUtil.isEmpty(modelIdList)) {
            return true;
        }
        List<PcsDeProcInst> instList = baseMapper.selectList(
                new LambdaQueryWrapper<PcsDeProcInst>().
                        in(PcsDeProcInst::getModelId, modelIdList));
        if (CollUtil.isEmpty(instList)) {
            return true;
        }
        List<Long> instIdList = instList.stream().map(PcsDeProcInst::getId).toList();
        pcsDeProcInstBpmnMapper.deleteByIds(instIdList);
        deTaskService.deleteByInst(instIdList);
        deTransitionService.deleteByInst(instIdList);
        deVariableService.deleteByInst(instIdList);
        return this.remove(new LambdaQueryWrapper<PcsDeProcInst>().in(PcsDeProcInst::getModelId, modelIdList));
    }

    /**
     * 根据模型ID查询流程实例
     *
     * @param modelId 模型ID
     * @return 流程实例
     */
    public PcsDeProcInst getByModelId(Long modelId, Long orgId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<PcsDeProcInst>()
                .eq(PcsDeProcInst::getModelId, modelId)
                .eq(PcsDeProcInst::getIsEnabled, true)
                .eq(PcsDeProcInst::getOrgId, orgId)
                .orderByDesc(PcsDeProcInst::getVersion));
    }

    /**
     * 禁用数据
     *
     * @param modelIdList 流程实例ID集合
     */
    public void disableEnable(List<Long> modelIdList) {
        if (CollUtil.isEmpty(modelIdList)) {
            return;
        }
        LambdaUpdateWrapper<PcsDeProcInst> updateWrapper = new LambdaUpdateWrapper<PcsDeProcInst>()
                .set(PcsDeProcInst::getIsEnabled, Boolean.FALSE)
                .in(CollUtil.isNotEmpty(modelIdList), PcsDeProcInst::getModelId, modelIdList)
                .eq(PcsDeProcInst::getOrgId, SecurityUtil.getUser().getOrgId());
        update(updateWrapper);
    }

    /**
     * 是否有部署
     *
     * @param modelIds 模型ID集合
     * @return 是否有部署
     */
    public boolean hasDeploy(List<Long> modelIds) {
        if (CollUtil.isEmpty(modelIds)) {
            return Boolean.FALSE;
        }
        LambdaQueryWrapper<PcsDeProcInst> lambdaQueryWrapper = new LambdaQueryWrapper<PcsDeProcInst>()
                .eq(PcsDeProcInst::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(CollUtil.isNotEmpty(modelIds), PcsDeProcInst::getModelId, modelIds)
                .eq(PcsDeProcInst::getIsEnabled, Boolean.TRUE);
        return count(lambdaQueryWrapper) > NumberConstants.LONG_ZERO;
    }
}

