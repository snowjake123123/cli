package com.huake.erp.bp.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.dao.BpChargeUserMapper;
import com.huake.erp.bp.entity.BpChargeUser;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 业务伙伴分管人服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-31
 */
@Service
public class BpChargeUserService extends ServiceImpl<BpChargeUserMapper, BpChargeUser> {

    @Resource
    private BpChargeUserService chargeUserService;
    @Resource
    private BpChargeUserMapper chargeUserMapper;
    @Resource
    private SysUserService sysUserService;

    /**
     * 批量添加 供货商/承运商/服务商 的分管人信息
     *
     * @param chargeUserIds 分管人id集合
     * @param objId         相关类型id
     * @param objType       相关类型
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "bp:charge", allEntries = true)
    public void insertChargeUser(List<Long> chargeUserIds, Long objId, Integer objType) {
        List<BpChargeUser> chargeUserList = new ArrayList<>();
        Long orgId = SecurityUtil.getUser().getOrgId();
        for (Long chargeUserId : chargeUserIds) {
            BpChargeUser bpChargeUser = new BpChargeUser();
            bpChargeUser.setObjType(objType);
            bpChargeUser.setObjId(objId);
            bpChargeUser.setUserId(chargeUserId);
            bpChargeUser.setOrgId(orgId);
            chargeUserList.add(bpChargeUser);
        }
        chargeUserService.saveBatch(chargeUserList);
    }

    /**
     * 获取分管人信息集合
     *
     * @param id      关联id
     * @param objType 关联类型
     * @return 分管人信息集合
     */
    @Cacheable(cacheNames = "bp:charge:id", unless = "#result.code != 200 || #result.data == null")
    public BaseResult<List<BpChargeUserRespVo>> getChargeUserList(Long id, Integer objType) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<BpChargeUserRespVo> chargeUserList = chargeUserMapper.getChargeUserList(id, objType, orgId);
        return BaseResult.ofSuccess(chargeUserList);
    }

    /**
     * 获取分管人信息集合
     *
     * @param objId   关联id
     * @param objType 关联类型
     * @param orgId   组织ID
     * @return 分管人信息集合
     */
    @Cacheable(cacheNames = "bp:charge:user", unless = "#result.isEmpty()")
    public List<Long> getBpChargeUserId(Long objId, Integer objType, Long orgId) {
        return chargeUserMapper.getBpChargeUserId(objId, objType, orgId);
    }


    /**
     * 根据关联id获取分管人信息
     *
     * @param objIdList 关联id集合
     * @return 分管人信息
     */
//    @Cacheable(cacheNames = "bp:charge:obj", unless = "#result.isEmpty()")
    public List<BpChargeUserRespVo> getChargeUserByObjIds(Collection<Long> objIdList) {
        List<BpChargeUserRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(objIdList)) {
            return result;
        }
        LambdaQueryWrapper<BpChargeUser> queryWrapper = new LambdaQueryWrapper<BpChargeUser>()
                .in(BpChargeUser::getObjId, objIdList)
                .eq(BpChargeUser::getOrgId, SecurityUtil.getUser().getOrgId());
        List<BpChargeUser> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            return result;
        }

        // 获取用户信息
        List<Long> userIds = list.stream().map(BpChargeUser::getUserId).collect(Collectors.toSet()).stream().toList();
        Map<Long, String> sysUserMap = sysUserService.getUserByIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));

        for (BpChargeUser bpChargeUser : list) {
            BpChargeUserRespVo vo = new BpChargeUserRespVo();
            BeanUtil.copyProperties(bpChargeUser, vo);
            vo.setChargeUserId(bpChargeUser.getUserId());
            vo.setChargeUserName(sysUserMap.getOrDefault(bpChargeUser.getUserId(), StringUtils.EMPTY));
            result.add(vo);
        }
        return result;
    }

    // ... existing code ...

    /**
     * 获取启用状态的分管用户信息
     * <p>
     * 根据对象ID列表查询对应的分管用户，并过滤出仅包含启用状态的用户，
     * 最终按对象ID分组返回用户ID列表的映射关系。
     * </p>
     *
     * @param objIdList 对象ID集合，用于查询关联的分管用户信息
     * @return Map&lt;Long, List&lt;Long&gt;&gt; 以对象ID为键，对应的启用状态用户ID列表为值的映射关系
     * - Key: 对象ID（objId）
     * - Value: 该对象下所有启用状态的分管用户ID列表
     */
    public Map<Long, List<Long>> getEnabledChargeUsers(List<Long> objIdList) {
        Map<Long, List<Long>> result = new HashMap<>();
        if (CollUtil.isEmpty(objIdList)) {
            return result;
        }
        LambdaQueryWrapper<BpChargeUser> queryWrapper = new LambdaQueryWrapper<BpChargeUser>()
                .in(BpChargeUser::getObjId, objIdList)
                .eq(BpChargeUser::getOrgId, SecurityUtil.getUser().getOrgId());
        List<BpChargeUser> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            return result;
        }

        // 获取并过滤启用状态的用户信息
        List<Long> userIds = list.stream().map(BpChargeUser::getUserId).collect(Collectors.toSet()).stream().toList();
        List<Long> enabledUserIds = sysUserService.filterEnabledUserIds(userIds);
        if (CollUtil.isEmpty(enabledUserIds)) {
            return result;
        }
        list = list.stream().filter(item -> enabledUserIds.contains(item.getUserId())).collect(Collectors.toList());
        if (CollUtil.isEmpty(list)) {
            return result;
        }

        // 按对象ID分组，构建对象ID与启用用户ID列表的映射关系
        return list.stream().collect(Collectors.groupingBy(BpChargeUser::getObjId,
                Collectors.mapping(BpChargeUser::getUserId, Collectors.toList())));
    }

}
