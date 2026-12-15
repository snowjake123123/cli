package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysRuleFieldWidth;
import com.huake.erp.model.system.entity.SysRuleFieldWidthUser;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysRuleFieldWidthMapper;
import com.huake.erp.system.dao.SysRuleFieldWidthUserMapper;
import org.apache.commons.compress.utils.Lists;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 系统字段宽度配置(SysRuleFieldWidth)表服务实现类
 *
 * @author sunxk
 * @since 2023-12-06
 */
@Service
public class SysRuleFieldWidthService extends ServiceImpl<SysRuleFieldWidthMapper, SysRuleFieldWidth> {

    @Resource
    private SysRuleFieldWidthMapper sysRuleFieldWidthMapper;
    @Resource
    private SysRuleFieldWidthUserMapper ruleFieldWidthUserMapper;

    @Resource
    private HttpServletRequest servletRequest;


    /**
     * 分页查询
     *
     * @param pageType 页面类型
     * @return 查询结果，返回SysRuleFieldWidth类型的列表
     */
    @Cacheable(value = "column_width", key = "#menuKey + ':' + #pageType + ':' + #pageType + ':' + #userId",
            unless = "#result?.size() == 0")
    public List<SysRuleFieldWidth> getList(Long userId, Long orgId, String menuKey, Integer pageType) {
        // 如果菜单键为空，则直接返回空列表
        if (CharSequenceUtil.isBlank(menuKey)) {
            return Lists.newArrayList();
        }
        Long menuId = Long.valueOf(menuKey);

        // 查询用户自定义的列宽度设置
        List<SysRuleFieldWidth> userWidths = ruleFieldWidthUserMapper.getList(pageType, orgId, userId, menuId);
        // 查询组织自定义的列宽度设置
        List<SysRuleFieldWidth> customWidths = sysRuleFieldWidthMapper.getList(pageType, orgId, menuId);
        // 查询系统默认的列宽度设置
        List<SysRuleFieldWidth> defaultList = sysRuleFieldWidthMapper.getDefaultList(pageType, menuId);

        // 如果自定义、组织定义和默认列表都为空，则返回空列表
        if (CollUtil.isEmpty(userWidths) && CollUtil.isEmpty(customWidths) && CollUtil.isEmpty(defaultList)) {
            return Lists.newArrayList();
        }

        // 如果只有默认列表不为空，则直接返回默认列表
        if (CollUtil.isEmpty(userWidths) && CollUtil.isEmpty(customWidths) && CollUtil.isNotEmpty(defaultList)) {
            return defaultList;
        }

        // 如果只有组织定义列表不为空，则直接返回组织定义列表
        if (CollUtil.isEmpty(userWidths) && CollUtil.isEmpty(defaultList) && CollUtil.isNotEmpty(customWidths)) {
            return customWidths;
        }
        // 如果只有自定义列表不为空，则直接返回自定义列表
        if (CollUtil.isNotEmpty(userWidths) && CollUtil.isEmpty(defaultList) && CollUtil.isEmpty(customWidths)) {
            return userWidths;
        }
        // 将自定义列表转换为映射，以便快速查找
        Map<String, Integer> userWidthsMap = userWidths.stream()
                .collect(Collectors.toMap(SysRuleFieldWidth::getFieldCode, SysRuleFieldWidth::getFieldWidth, (k, v) -> v));
        // 遍历组织列表，将未在自定义列表中出现的项添加到自定义列表中
        for (SysRuleFieldWidth customWidth : customWidths) {
            if (!userWidthsMap.containsKey(customWidth.getFieldCode())) {
                userWidths.add(customWidth);
                userWidthsMap.put(customWidth.getFieldCode(), customWidth.getFieldWidth());
            }
        }
        // 遍历默认列表，将未在自定义列表中出现的项添加到自定义列表中
        for (SysRuleFieldWidth defaultWidth : defaultList) {
            if (!userWidthsMap.containsKey(defaultWidth.getFieldCode())) {
                userWidths.add(defaultWidth);
                userWidthsMap.put(defaultWidth.getFieldCode(), defaultWidth.getFieldWidth());
            }
        }
        return userWidths;
    }

    /**
     * 新增数据
     *
     * @param ruleFieldWidth 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "column_width", allEntries = true)
    public BaseResult<Boolean> insertOrUpdate(SecurityUserInfo userInfo, SysRuleFieldWidth ruleFieldWidth) {
        Long orgId = userInfo.getOrgId();
        String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
        Long menuId = Long.valueOf(menuKey);
        if (userInfo.isOrgGeneralManager()) {
            orgUpsert(ruleFieldWidth, orgId, menuId);
        }
        userUpsert(ruleFieldWidth, userInfo, menuId);
        return BaseResult.ofSuccess();
    }

    private void userUpsert(SysRuleFieldWidth ruleFieldWidth, SecurityUserInfo userInfo, Long menuId) {
        // 先物理删除
        LambdaQueryWrapper<SysRuleFieldWidthUser> queryUpdateWrapper = new LambdaQueryWrapper<>();
        queryUpdateWrapper.eq(SysRuleFieldWidthUser::getMenuId, menuId)
                .eq(SysRuleFieldWidthUser::getOrgId, userInfo.getOrgId())
                .eq(SysRuleFieldWidthUser::getUserId, userInfo.getUserId())
                .eq(SysRuleFieldWidthUser::getPageType, ruleFieldWidth.getPageType())
                .eq(SysRuleFieldWidthUser::getFieldCode, ruleFieldWidth.getFieldCode());
        // 如果存在则更新
        SysRuleFieldWidthUser sysRuleFieldWidthUser = ruleFieldWidthUserMapper.selectOne(queryUpdateWrapper);
        if (Objects.nonNull(sysRuleFieldWidthUser)) {
            sysRuleFieldWidthUser.setFieldWidth(ruleFieldWidth.getFieldWidth());
            ruleFieldWidthUserMapper.updateById(sysRuleFieldWidthUser);
        } else {
            SysRuleFieldWidthUser ruleFieldWidthUser = new SysRuleFieldWidthUser();
            BeanUtil.copyProperties(ruleFieldWidth, ruleFieldWidthUser);
            ruleFieldWidthUser.setOrgId(userInfo.getOrgId());
            ruleFieldWidthUser.setUserId(userInfo.getUserId());
            ruleFieldWidthUser.setMenuId(menuId);
            ruleFieldWidthUserMapper.insert(ruleFieldWidthUser);
        }
    }

    private void orgUpsert(SysRuleFieldWidth ruleFieldWidth, Long orgId, Long menuId) {
        // 先物理删除
        LambdaQueryWrapper<SysRuleFieldWidth> queryUpdateWrapper = new LambdaQueryWrapper<>();
        queryUpdateWrapper.eq(SysRuleFieldWidth::getMenuId, menuId)
                .eq(SysRuleFieldWidth::getOrgId, orgId)
                .eq(SysRuleFieldWidth::getPageType, ruleFieldWidth.getPageType())
                .eq(SysRuleFieldWidth::getFieldCode, ruleFieldWidth.getFieldCode());
        // 如果存在则更新
        SysRuleFieldWidth sysRuleFieldWidth = baseMapper.selectOne(queryUpdateWrapper);
        if (Objects.nonNull(sysRuleFieldWidth)) {
            sysRuleFieldWidth.setFieldWidth(ruleFieldWidth.getFieldWidth());
            baseMapper.updateById(sysRuleFieldWidth);
        } else {
            ruleFieldWidth.setOrgId(orgId);
            ruleFieldWidth.setMenuId(menuId);
            baseMapper.insert(ruleFieldWidth);
        }
    }


}

