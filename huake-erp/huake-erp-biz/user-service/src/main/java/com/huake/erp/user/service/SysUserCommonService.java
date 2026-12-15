package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysUser;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用户公共服务类
 *
 * @author heyangyang
 * @since 2025-07-02
 */

@Service
public class SysUserCommonService extends ServiceImpl<SysUserMapper, SysUser> {

    /**
     * 设置用户名称
     *
     * @param list         用户集合
     * @param userIdFunc   用户ID
     * @param userNameFunc 用户名称
     * @param <T>          泛型
     */
    public <T> void setUserName(List<T> list, Function<T, Long> userIdFunc, BiConsumer<T, String> userNameFunc) {
        if (CollUtil.isEmpty(list)) {
            return;
        }

        Set<Long> userIdList = list.stream()
                .map(userIdFunc)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (CollUtil.isEmpty(userIdList)) {
            return;
        }

        // 获取分管人信息
        List<SysUser> userList = listByIds(userIdList);
        if (CollUtil.isEmpty(userList)) {
            return;
        }

        Map<Long, String> userNameMap = userList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        // 设置分管人信息
        for (T t : list) {
            String chargeUserName = userNameMap.getOrDefault(userIdFunc.apply(t), StringUtils.EMPTY);
            userNameFunc.accept(t, chargeUserName);
        }
    }

}
