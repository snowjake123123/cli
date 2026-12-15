package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.SysOrgSchemeField;
import com.huake.erp.model.system.vo.resp.SysOrgFieldSchemeVo;
import com.huake.erp.model.system.vo.resp.SysOrgFieldSimpleVo;
import com.huake.erp.system.dao.SysOrgSchemeFieldMapper;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 公司全局页面字段配置(SysOrgSchemeField)表服务实现类
 *
 * @author wangkai
 * @since 2023-08-03
 */
@Service("sysOrgSchemeFieldService")
public class SysOrgSchemeFieldService extends ServiceImpl<SysOrgSchemeFieldMapper, SysOrgSchemeField> {

    private static void applyListFieldI18n(String lang, List<SysOrgFieldSchemeVo> newList) {
        if (StringUtils.isNotEmpty(lang) && !lang.equals("zh")) {
            newList.forEach(m -> {
                m.setSchemeName("List");
                m.getFieldList().forEach(f -> f.setFieldName(f.getFieldCode()));
            });
        }
    }

    /**
     * 查询字段
     *
     * @param menuId 菜单ID
     * @return list
     */
    public List<SysOrgFieldSchemeVo> listField(Long menuId) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        // 应有字段
        List<SysOrgFieldSchemeVo> list = baseMapper.listField(menuId, orgId);
        // 已存字段
        List<SysOrgSchemeField> savedList = baseMapper.list(menuId, orgId);
        Map<Long, List<SysOrgSchemeField>> savedMap = savedList.stream()
                .collect(Collectors.groupingBy(SysOrgSchemeField::getSchemeId));
        // 新增加的字段，存入
        List<SysOrgSchemeField> insertList = new ArrayList<>();
        for (SysOrgFieldSchemeVo s : list) {
            List<SysOrgFieldSimpleVo> fieldList = s.getFieldList();
            if (CollUtil.isEmpty(fieldList)
                    || (fieldList.size() == 1 && fieldList.get(0).getFieldId() == null)) {
                continue;
            }
            Map<Long, SysOrgFieldSimpleVo> simpleVoMap = fieldList.stream().collect(Collectors.toMap(SysOrgFieldSimpleVo::getFieldId, Function.identity()));
            List<SysOrgSchemeField> exists = CollUtil.defaultIfEmpty(savedMap.get(s.getId()), new ArrayList<>());

            // 新增的
            List<Long> insertIdList = CollUtil.subtractToList(
                    fieldList.stream().map(SysOrgFieldSimpleVo::getFieldId).toList(),
                    exists.stream().map(SysOrgSchemeField::getFieldId).toList());
            Map<Long, SysOrgFieldSimpleVo> collect = fieldList.stream().collect(Collectors.toMap(SysOrgFieldSimpleVo::getFieldId, Function.identity()));

            AtomicInteger sort = new AtomicInteger(1);
            insertList.addAll(insertIdList.stream().map(id -> {
                SysOrgSchemeField f = new SysOrgSchemeField();
                f.setFieldId(id);
                f.setSchemeId(s.getId());
                f.setOrgId(orgId);
                f.setIsShow(true);
                f.setIsHidden(collect.get(id).getIsHidden());
                f.setSort(sort.getAndIncrement());
                SysOrgFieldSimpleVo sysOrgFieldSimpleVo = simpleVoMap.get(id);
                if (Objects.nonNull(sysOrgFieldSimpleVo)) {
                    f.setSort(sysOrgFieldSimpleVo.getSort());
                }
                return f;
            }).toList());
        }
        String lang = UserLocaleContextHolder.getLocale().getLanguage();
        if (CollUtil.isEmpty(insertList)) {
            applyListFieldI18n(lang, list);
            return list;
        }
        saveBatch(insertList);
        List<SysOrgFieldSchemeVo> newList = baseMapper.listField(menuId, orgId);
        applyListFieldI18n(lang, newList);
        return newList;
    }

    /**
     * 更新显示隐藏
     *
     * @param field entity
     */
    public Integer updateShow(SysOrgSchemeField field) {
        return baseMapper.update(new LambdaUpdateWrapper<SysOrgSchemeField>()
                .set(SysOrgSchemeField::getIsShow, field.getIsShow())
                .set(SysOrgSchemeField::getIsHidden, field.getIsHidden())
                .eq(SysOrgSchemeField::getId, field.getId()));
    }

    /**
     * 更新排序
     *
     * @param idList id list
     * @return 受影响行
     */
    public Integer updateSort(List<Long> idList) {
        AtomicInteger sort = new AtomicInteger(1);
        List<SysOrgSchemeField> fields = idList.stream().map(id -> {
            SysOrgSchemeField f = new SysOrgSchemeField();
            f.setId(id);
            f.setSort(sort.getAndIncrement());
            return f;
        }).toList();
        updateBatchById(fields);
        return fields.size();
    }

    /**
     * 删除配置
     *
     * @param fieldId 字段ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long fieldId) {
        baseMapper.delete(new LambdaQueryWrapper<SysOrgSchemeField>()
                .eq(SysOrgSchemeField::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SysOrgSchemeField::getFieldId, fieldId));
    }
}

