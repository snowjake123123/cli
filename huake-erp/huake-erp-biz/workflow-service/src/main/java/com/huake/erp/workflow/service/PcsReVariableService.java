package com.huake.erp.workflow.service;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsReVariable;
import com.huake.erp.workflow.dao.CustomFormFieldMapper;
import com.huake.erp.workflow.dao.PcsReVariableMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 流程类型
 *
 * @author wangkai
 * @since 2023-02-20
 */
@Slf4j
@Service
public class PcsReVariableService extends ServiceImpl<PcsReVariableMapper, PcsReVariable> {

    @Resource
    private MessageSource messageSource;
    @Resource
    private CustomFormFieldMapper customFormFieldMapper;

    /**
     * 查询单据的所有变量
     *
     * @param billId 单据ID
     * @return 列表
     */
    public BaseResult<List<PcsReVariable>> list(Long billId) {
        List<PcsReVariable> record = this.baseMapper.selectListByBillId(billId);
        if (record == null || record.isEmpty()) {
            return BaseResult.ofSuccess(listCustomFormVariables(billId, SecurityUtil.getUser().getOrgId()));
        }
        // 国际化处理
        applyBillNameI18n(record);
        return BaseResult.ofSuccess(record);
    }

    /**
     * 自定义表单流程变量按历史版本字段返回，同时兼容前端继续传 formId 的场景。
     *
     * @param billId 单据ID
     * @param orgId  组织ID
     * @return 变量列表
     */
    private List<PcsReVariable> listCustomFormVariables(Long billId, Long orgId) {
        Long historyId = resolveCustomFormHistoryId(billId, orgId);
        if (JHLongUtil.isNullOrZero(historyId)) {
            return new ArrayList<>();
        }
        return customFormFieldMapper.selectFieldListByHistoryId(historyId, orgId).stream()
                .map(field -> {
                    PcsReVariable variable = new PcsReVariable();
                    variable.setId(field.getId());
                    variable.setBillId(historyId);
                    variable.setOrgId(orgId);
                    variable.setName(StringUtils.defaultIfBlank(field.getFieldName(), field.getFieldCode()));
                    variable.setDescription(StringUtils.defaultIfBlank(field.getFieldName(), field.getFieldCode()));
                    variable.setFColumn(field.getFieldCode());
                    return variable;
                })
                .toList();
    }

    private Long resolveCustomFormHistoryId(Long billId, Long orgId) {
        if (JHLongUtil.isNullOrZero(billId) || JHLongUtil.isNullOrZero(orgId)) {
            return null;
        }
        Long historyCount = customFormFieldMapper.countCustomFormByHistoryId(billId, orgId);
        if (Objects.nonNull(historyCount) && historyCount > 0) {
            return billId;
        }
        Long formCount = customFormFieldMapper.countCustomFormByFormId(billId, orgId);
        if (Objects.nonNull(formCount) && formCount > 0) {
            return customFormFieldMapper.selectActiveHistoryId(billId, orgId);
        }
        return null;
    }

    private void applyBillNameI18n(List<PcsReVariable> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        for (PcsReVariable variable : records) {
            if (variable != null && StringUtils.isNotBlank(variable.getFColumn()) && StringUtils.isNotBlank(variable.getBillCode())) {
                String billKey = "variable." + variable.getBillCode() + "." + variable.getFColumn();
                String i18nBillName = messageSource.getMessage(billKey, null, variable.getName(), locale);
                variable.setName(i18nBillName);
            }
        }
    }
}
