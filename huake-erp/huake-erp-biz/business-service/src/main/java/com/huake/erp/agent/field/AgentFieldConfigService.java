package com.huake.erp.agent.field;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.vo.resp.SysFieldSchemeModuleVo;
import com.huake.erp.system.dao.SysRuleBillMapper;
import com.huake.erp.user.dao.SysRoleFieldMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 读取本组织「字段配置」（系统设置 → 账套管理 → 字段配置）中某单据的必录与隐藏设置，与网页新建页面同源
 *
 * @author kian
 * @since 2026-10-30
 */
@Service
@RequiredArgsConstructor
public class AgentFieldConfigService {

    private final SysRuleBillMapper sysRuleBillMapper;

    private final SysRoleFieldMapper sysRoleFieldMapper;

    /**
     * 某字段在字段配置中的设置
     *
     * @param required 是否必录
     * @param show     是否显示（隐藏的字段网页不可填写）
     */
    public record FieldSetting(boolean required, boolean show) {
    }

    /**
     * 本组织某单据的字段设置
     *
     * @param orgId    组织
     * @param billCode 单据编码，为空返回空
     * @return 模块代码.字段代码 → 设置
     */
    public Map<String, FieldSetting> settings(Long orgId, String billCode) {
        Map<String, FieldSetting> map = new HashMap<>();
        if (orgId == null || CharSequenceUtil.isBlank(billCode)) {
            return map;
        }
        SysRuleBill bill = sysRuleBillMapper.selectOne(new LambdaQueryWrapper<SysRuleBill>()
                .eq(SysRuleBill::getBillCode, billCode).last("limit 1"));
        if (bill == null) {
            return map;
        }
        for (SysFieldSchemeModuleVo module : CollUtil.emptyIfNull(sysRoleFieldMapper.listWriteField(orgId, bill.getId()))) {
            CollUtil.emptyIfNull(module.getFieldList()).stream().filter(Objects::nonNull).forEach(f -> map.put(
                    module.getMdlCode() + "." + f.getFieldCode(),
                    new FieldSetting(Boolean.TRUE.equals(f.getIsRequired()), !Boolean.FALSE.equals(f.getIsShow()))));
        }
        return map;
    }
}
