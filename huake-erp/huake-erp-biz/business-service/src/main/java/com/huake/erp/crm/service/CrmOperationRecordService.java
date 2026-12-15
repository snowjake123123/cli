package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmOperationRecordMapper;
import com.huake.erp.crm.entity.CrmOperationRecord;
import com.huake.erp.crm.vo.req.CrmOperationRecordPageVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.service.SysParamSettingService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 客户操作记录服务实现类
 *
 * @author heyangyang
 * @since 2023-03-17
 */
@Service
public class CrmOperationRecordService extends ServiceImpl<CrmOperationRecordMapper, CrmOperationRecord> {
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private SysParamSettingService sysParamSettingService;

    /**
     * 客户操作记录分页信息
     *
     * @param pageVo 分页查询条件
     * @return 客户操作记录
     */
    public BaseResult<Page<CrmOperationRecord>> pageCrmOperationRecord(CrmOperationRecordPageVo pageVo) {
        fillQueryContext(pageVo);
        if (CollUtil.isNotEmpty(pageVo.getOperateTypes())
                && !new HashSet<>(OperateTypeEnum.CRM_OPERATION_RECORD_VISIBLE_TYPE_VALUES).containsAll(pageVo.getOperateTypes())) {
            return BaseResult.ofFail(CustomerErrorCode.THERE_ARE_OPERATION_TYPES_THAT_ARE_NOT_SUPPORTED_YET);
        }
        if (CollUtil.isEmpty(pageVo.getOperateTypes())) {
            pageVo.setOperateTypes(OperateTypeEnum.CRM_OPERATION_RECORD_VISIBLE_TYPE_VALUES);
        }
        Page<CrmOperationRecord> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        Page<CrmOperationRecord> pageResult = baseMapper.pageCrmOperationRecord(page, pageVo);
        if (CollUtil.isNotEmpty(pageResult.getRecords())) {
            Locale locale = UserLocaleContextHolder.getLocale();
            pageResult.getRecords().forEach(r -> r.setType(getOperateTypeName(r.getTypeValue(), locale)));
        }
        return BaseResult.ofSuccess(pageResult);
    }

    /**
     * 操作类型动态漏斗
     *
     * @param pageVo 分页查询条件
     * @return 操作类型动态漏斗
     */
    public BaseResult<Page<DownListVo>> funnelOperateType(CrmOperationRecordPageVo pageVo) {
        fillQueryContext(pageVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        Page<DownListVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        Page<DownListVo> pageResult = baseMapper.funnelOperateType(page, pageVo);
        if (CollUtil.isNotEmpty(pageResult.getRecords())) {
            pageResult.getRecords().forEach(item -> item.setValue(getOperateTypeName(item.getId().intValue(), locale)));
        }
        return BaseResult.ofSuccess(pageResult);
    }

    /**
     * 最新的记录（每一个客户最新一条）
     *
     * @param customerIds 客户id
     * @param type        操作类型
     * @return 最新记录
     */
    public List<CrmOperationRecord> getLastRecordByCustomerIds(List<Long> customerIds, Integer type) {
        return baseMapper.getLastRecordByCustomerIds(customerIds, type);
    }

    private void fillQueryContext(CrmOperationRecordPageVo pageVo) {
        pageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        pageVo.setUserId(SecurityUtil.getUser().getUserId());
        pageVo.setDeptIdsPermission(crmOpenPoolService.getAllDeptIds());
        setNewCustomerDate(pageVo);
    }

    private String getOperateTypeName(Integer operateType, Locale locale) {
        return i18nConverter.convertConstant(OperateTypeEnum.getI18nKeyByValue(operateType), locale);
    }

    private void setNewCustomerDate(CrmOperationRecordPageVo pageVo) {
        if (Objects.nonNull(pageVo.getRange()) && pageVo.getRange() == 3) {
            SysParamSetting paramSettingValue = sysParamSettingService.getParamSettingValue(SysParamKeyEnum.CRM_NEW_SHOW_SCOPE.getParamKey());
            if (Objects.nonNull(paramSettingValue) && StringUtils.isNotBlank(paramSettingValue.getParamValue())) {
                int days = NumberUtil.parseInt(paramSettingValue.getParamValue());
                Date date = DateUtil.offsetDay(DateUtil.beginOfDay(new Date()), -days);
                pageVo.setNewCustomerDate(date);
            }
        }
    }
}
