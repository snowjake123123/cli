package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysBatchNumberRule;
import com.huake.erp.model.system.entity.SysCodeRuleNumber;
import com.huake.erp.model.system.vo.req.SysBatchNumberRuleAddVo;
import com.huake.erp.model.system.vo.req.SysBatchNumberRuleReqVo;
import com.huake.erp.model.system.vo.req.SysBatchNumberRuleUpdateVo;
import com.huake.erp.model.system.vo.resp.SysBatchNumberRuleVo;
import com.huake.erp.model.system.vo.resp.SysCodeRuleVo;
import com.huake.erp.system.dao.SysBatchNumberRuleMapper;
import com.huake.erp.system.dao.SysCodeRuleNumberMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2022-11-25
 */
@Slf4j
@Service("sysBatchNumberRuleService")
public class SysBatchNumberRuleService {

    @Resource
    private SysBatchNumberRuleMapper sysBatchNumberRuleMapper;


    @Resource
    private SysCodeRuleNumberMapper sysCodeRuleNumberMapper;


    /**
     * 批号规则分页列表查询
     *
     * @param reqVo
     * @return
     */
    public BaseResult<Page<SysBatchNumberRuleVo>> batchNumberRuleList(SysBatchNumberRuleReqVo reqVo) {
        Page<SysCodeRuleVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(sysBatchNumberRuleMapper.getBatchNumberRuleList(reqVo, page));
    }

    /**
     * 查询批号规则详情
     *
     * @param batchId 批号规则id
     * @return 可用最新的字符串
     */
    public BaseResult<SysBatchNumberRule> getBatchInfoById(Long batchId) {
        return BaseResult.ofSuccess(sysBatchNumberRuleMapper.getBatchNumberById(batchId));
    }


    /**
     * @param batchNumberRuleAddVo
     * @return
     */
    public BaseResult<Integer> insertBatchNumberRule(SysBatchNumberRuleAddVo batchNumberRuleAddVo) {
        //查询是否有启动状态的批号规则,如果存在，则新插入数据状态为未启用
        int count = sysBatchNumberRuleMapper.getEnableBatchNumberRuleCount();

        SysBatchNumberRule batchNumberRule = new SysBatchNumberRule();
        BeanUtil.copyProperties(batchNumberRuleAddVo, batchNumberRule);
        if (count > 0) {
            batchNumberRule.setCodeStatus(EnableDisableEnum.DISABLE.getValue());
        } else {
            batchNumberRule.setCodeStatus(EnableDisableEnum.ENABLE.getValue());
        }
        batchNumberRule.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        batchNumberRule.setCreateBy(SecurityUtil.getUser().getUserId());
        batchNumberRule.setCreateTime(new Date());
        return BaseResult.ofSuccess(sysBatchNumberRuleMapper.insert(batchNumberRule));
    }

    /**
     * @param ids
     * @return
     */
    public BaseResult<Integer> deleteBatchNumberRules(List<Long> ids) {
        //校验是否存在
        List<SysBatchNumberRule> sysBatchNumberRules = sysBatchNumberRuleMapper.selectByIds(ids);
        List<SysBatchNumberRule> collect = sysBatchNumberRules.stream()
                .filter(item -> item.getCodeStatus().equals(EnableDisableEnum.ENABLE.getValue()))
                .toList();
        if (!CollectionUtils.isEmpty(collect)) {
            SysCodeRuleNumber batchNumberRule = sysCodeRuleNumberMapper.selectCodeNumberByBillId(-1, collect.get(0).getCodePreview());
            if (batchNumberRule != null) {
                return BaseResult.ofFail(AdminErrorCode.CODE_RULE_ALREADY_USED);
            }
        }
        return BaseResult.ofSuccess(sysBatchNumberRuleMapper.logicalDeleteByBatchIds(ids));
    }

    /**
     * 更新批号规则
     *
     * @param batchNumberRuleUpdateVo
     * @return
     */
    public BaseResult<Integer> updateBatchNumberInfo(SysBatchNumberRuleUpdateVo batchNumberRuleUpdateVo) {
        SysBatchNumberRule batchNumberRule = new SysBatchNumberRule();
        BeanUtil.copyProperties(batchNumberRuleUpdateVo, batchNumberRule);
        batchNumberRule.setUpdateBy(SecurityUtil.getUser().getUserId());
        batchNumberRule.setUpdateTime(new Date());
        return BaseResult.ofSuccess(sysBatchNumberRuleMapper.updateBatchNumberRuleInfo(batchNumberRule));
    }

    /**
     * 启用停用
     *
     * @param reqVo 启用禁用参数
     * @return
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        //校验，存在启用状态的规则则不能修改为启用
        if (reqVo.getStatus() == 0) {
            int count = sysBatchNumberRuleMapper.getEnableBatchNumberRuleCount();
            if (count > 0 || reqVo.getIdList().size() > 1) {
                return BaseResult.ofFail(AdminErrorCode.ONLY_ONE_BATCH_NUMBER_RULE_PERMIT);
            }
        }
        return BaseResult.ofSuccess(sysBatchNumberRuleMapper.enableOrDisable(reqVo.getIdList(), reqVo.getStatus()));
    }

    /**
     * 查询启用的批号规则
     *
     * @return 启用的批号规则
     */
    public BaseResult<SysBatchNumberRule> enableRule() {
        // 批号规则启用状态
        List<SysBatchNumberRule> batchNumberRules = sysBatchNumberRuleMapper.enableRule();
        if (CollUtil.isEmpty(batchNumberRules)) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofSuccess(batchNumberRules.get(0));
    }
}
