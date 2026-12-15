package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Maps;
import com.huake.erp.crm.dao.CrmGuidingSuggestionChargeUserMapper;
import com.huake.erp.crm.entity.CrmGuidingSuggestionChargeUser;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordRespVo;
import com.huake.erp.crm.vo.resp.CrmGuidingSuggestionChargeUserRespVo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 客户指导建议分管人信息 服务实现类
 *
 * @author heyangyang
 * @since 2023-11-29
 */
@Service
public class CrmGuidingSuggestionChargeUserService extends ServiceImpl<CrmGuidingSuggestionChargeUserMapper,
        CrmGuidingSuggestionChargeUser> implements IService<CrmGuidingSuggestionChargeUser> {

    @Resource
    private SysUserService sysUserService;

    /**
     * 新增或修改
     *
     * @param suggestionId 指导建议id
     * @param userIdList   分管人id列表
     */
    public void upsert(Long suggestionId, List<Long> userIdList) {
        LambdaQueryWrapper<CrmGuidingSuggestionChargeUser> lambdaQueryWrapper =
                getQueryWrapper(Collections.singletonList(suggestionId));
        remove(lambdaQueryWrapper);

        List<CrmGuidingSuggestionChargeUser> insertBatch = Lists.newArrayList();
        for (Long userId : userIdList) {
            CrmGuidingSuggestionChargeUser crmGuidingSuggestionChargeUser = new CrmGuidingSuggestionChargeUser();
            crmGuidingSuggestionChargeUser.setSuggestionId(suggestionId);
            crmGuidingSuggestionChargeUser.setUserId(userId);
            insertBatch.add(crmGuidingSuggestionChargeUser);
        }
        saveBatch(insertBatch);
    }

    /**
     * 根据指导建议id获取分管人信息
     *
     * @param suggestionId 指导建议id
     * @return 分管人信息
     */
    public List<CrmGuidingSuggestionChargeUserRespVo> getChargeUserBySuggestionId(Long suggestionId) {
        ArrayList<CrmGuidingSuggestionChargeUserRespVo> result = Lists.newArrayList();
        LambdaQueryWrapper<CrmGuidingSuggestionChargeUser> queryWrapper =
                getQueryWrapper(Collections.singletonList(suggestionId));
        List<CrmGuidingSuggestionChargeUser> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            return result;
        }
        List<Long> userIdList = list.stream().map(CrmGuidingSuggestionChargeUser::getUserId).toList();
        List<SysUser> userList = sysUserService.getUserByIds(userIdList);
        Map<Long, String> userMap = userList.stream()
                .collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        for (CrmGuidingSuggestionChargeUser crmGuidingSuggestionChargeUser : list) {
            CrmGuidingSuggestionChargeUserRespVo respVo = new CrmGuidingSuggestionChargeUserRespVo();
            respVo.setUserId(crmGuidingSuggestionChargeUser.getUserId());
            respVo.setChargeUserId(crmGuidingSuggestionChargeUser.getChargeUserId());
            respVo.setUserName(userMap.getOrDefault(crmGuidingSuggestionChargeUser.getUserId(), StringUtils.EMPTY));
            result.add(respVo);
        }
        return result;
    }

    /**
     * 根据指导建议id获取分管人姓名
     *
     * @param suggestionIds           指导建议id集合
     * @param crmSuggestionRecordList
     */
    public Map<Long, String> getUserNameBySuggestionIds(List<Long> suggestionIds, List<CrmFollowUpRecordRespVo> crmSuggestionRecordList) {
        Map<Long, String> result = Maps.newHashMap();
        if (CollUtil.isEmpty(suggestionIds)) {
            return result;
        }
        // 获取指导建议中的所有接收人信息
        List<CrmGuidingSuggestionChargeUser> list = list(getQueryWrapper(suggestionIds));
        if (CollUtil.isEmpty(list)) {
            return result;
        }
        // 获取用户信息
        List<Long> userIdList = list.stream().map(CrmGuidingSuggestionChargeUser::getUserId).toList();
        List<SysUser> userList = sysUserService.getUserByIds(userIdList);

        // 按指导建议id分组
        Map<Long, List<CrmGuidingSuggestionChargeUser>> suggestionMap = list.stream()
                .collect(Collectors.groupingBy(CrmGuidingSuggestionChargeUser::getSuggestionId));

        // 按指导建议id获取分管人姓名
        for (Long suggestionId : suggestionIds) {
            List<CrmGuidingSuggestionChargeUser> crmGuidingSuggestionChargeUsers = suggestionMap.get(suggestionId);
            if (CollUtil.isEmpty(crmGuidingSuggestionChargeUsers)) {
                result.put(suggestionId, StringUtils.EMPTY);
                continue;
            }

            // 获取分管人id
            List<Long> userIds = crmGuidingSuggestionChargeUsers.stream()
                    .map(CrmGuidingSuggestionChargeUser::getUserId)
                    .collect(Collectors.toList());
            // 获取分管人姓名
            result.put(suggestionId, userList.stream()
                    .filter(user -> userIds.contains(user.getUserId()))
                    .map(SysUser::getRealName).collect(Collectors.joining(StrPool.COMMA)));
        }
        return result;
    }

    /**
     * 根据指导建议id获取查询条件
     *
     * @param suggestionIdList 指导建议id集合
     * @return 查询条件
     */
    public LambdaQueryWrapper<CrmGuidingSuggestionChargeUser> getQueryWrapper(List<Long> suggestionIdList) {
        return new LambdaQueryWrapper<CrmGuidingSuggestionChargeUser>()
                .in(CrmGuidingSuggestionChargeUser::getSuggestionId, suggestionIdList);
    }

    /**
     * 根据指导建议id删除接收人信息
     *
     * @param suggestionIds 指导建议id集合
     */
    public void deleteBySuggestionIds(List<Long> suggestionIds) {
        if (CollUtil.isEmpty(suggestionIds)) {
            return;
        }
        remove(getQueryWrapper(suggestionIds));
    }
}
