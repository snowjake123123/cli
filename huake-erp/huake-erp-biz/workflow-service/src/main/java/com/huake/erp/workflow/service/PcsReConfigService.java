package com.huake.erp.workflow.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.workflow.entity.PcsReConfig;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.workflow.dao.PcsReConfigMapper;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 单据流程审核开关(PcsReConfig)表服务实现类
 *
 * @author wangkai
 * @since 2023-08-30
 */
@Service("pcsReConfigService")
public class PcsReConfigService extends ServiceImpl<PcsReConfigMapper, PcsReConfig> {

    @Resource
    private PcsReModelService pcsReModelService;

    @Resource
    private PcsDeProcInstService pcsDeProcInstService;
    @Resource
    private MessageSource messageSource;

    /**
     * 查询模块下的所有审核配置
     *
     * @param moduleId 模块ID
     * @return entity list
     */
    @Transactional(rollbackFor = Exception.class)
    public List<PcsReConfig> list(Long moduleId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 查询模块下所有开启流程的单据
        List<SysRuleBill> billList = baseMapper.listForModule(moduleId);
        Map<Long, SysRuleBill> billMap = billList.stream().collect(Collectors.toMap(SysRuleBill::getId, d -> d));
        List<PcsReConfig> list = baseMapper.selectList(new LambdaQueryWrapper<PcsReConfig>()
                .in(PcsReConfig::getBillId, billMap.keySet())
                .eq(PcsReConfig::getOrgId, user.getOrgId()));
        list.forEach(c -> {
                    c.setBillName(billMap.get(c.getBillId()).getBillName());
                    c.setBillCode(billMap.get(c.getBillId()).getBillCode());
                }
        );
        List<Long> noList = CollUtil.subtractToList(billMap.keySet(),
                list.stream().map(PcsReConfig::getBillId).toList());
        List<PcsReConfig> inserts = new ArrayList<>();
        for (Long billId : noList) {
            PcsReConfig config = new PcsReConfig();
            config.setId(IdWorker.getId());
            config.setBillId(billId);
            config.setBillName(billMap.get(billId).getBillName());
            config.setBillCode(billMap.get(billId).getBillCode());
            config.setOrgId(user.getOrgId());
            config.setTenantId(user.getTenantId());
            config.setIsApproveEnable(false);
            inserts.add(config);
        }
        this.saveBatch(inserts);

        list.addAll(inserts);
        // 国际化处理
        applyBillNameI18n(list);
        return list;
    }

    /**
     * 应用单据名称国际化处理
     *
     * @param list 审核配置列表
     */
    private void applyBillNameI18n(List<PcsReConfig> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (PcsReConfig config : list) {
            if (config != null && StringUtils.isNotBlank(config.getBillCode()) && StringUtils.isNotBlank(config.getBillName())) {
                String billKey = "bill." + config.getBillCode();
                String i18nBillName = messageSource.getMessage(billKey, null, config.getBillName(), locale);
                config.setBillName(i18nBillName);
            }
        }
    }

    /**
     * 查询流程是否开启审核
     *
     * @param modelId 流程模型ID
     * @return true-开启 false-未开启
     */
    @Cacheable(cacheNames = "pcs:config:approve")
    public boolean isOpenApproveForModel(Long modelId) {
        return Boolean.TRUE.equals(baseMapper.getApproveForModelId(
                modelId, SecurityUtil.getUser().getOrgId()));
    }

    /**
     * 查询菜单是否开启审核
     *
     * @param menuId 菜单ID
     * @return true-开启 false-未开启
     */
    public boolean isOpenApproveForMenu(Long menuId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return Boolean.TRUE.equals(baseMapper.getApproveForMenuId(
                menuId, user.getOrgId(), user.getTenantId()));
    }

    /**
     * 更改审核开关
     *
     * @param config 配置
     * @return count
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"pcs:config"}, allEntries = true)
    public BaseResult<Object> updateConfig(PcsReConfig config) {
        if (Objects.isNull(config.getIsApproveEnable())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        PcsReConfig c = baseMapper.selectById(config.getId());
        c.setIsApproveEnable(config.getIsApproveEnable());
        if (Boolean.FALSE.equals(c.getIsApproveEnable())) {
            // 关闭时，取消部署单据的所有流程
            pcsReModelService.cancelAll(c.getBillId());
        } else {
            List<PcsReModel> pcsReModels = pcsReModelService.listForBill(c.getBillId());
            List<Long> modelIds = pcsReModels.stream().map(PcsReModel::getId).toList();
            // 打开前，校验是否有部署的流程：如果没有，提示先部署流程；有则打开
            if (!pcsDeProcInstService.hasDeploy(modelIds)) {
                return BaseResult.ofSuccess(CommonErrorCode.CURRENT_DOCUMENT_HAS_NO_DEPLOYED_PROCESS);
            }
        }
        baseMapper.updateById(c);
        return BaseResult.ofSuccess();
    }
}

