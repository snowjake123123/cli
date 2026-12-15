package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.dao.OperationPermissionCheckMapper;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.OperationPermissionCheckReqVo;
import com.huake.erp.common.service.cache.ReflectionCache;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.util.ReflectionUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserAuthScopeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * 校验是否可以操作单据
 *
 * @author heyangyang
 * @since 2025-06-10
 */
@Service
@Slf4j
public class OperationPermissionCheckService implements Serializable {

    @Resource
    private SysUserAuthScopeService userAuthScopeService;
    @Resource
    private OperationPermissionCheckMapper operationPermissionCheckMapper;

    /**
     * 校验是否可以调整信息
     *
     * @param ids                      主键id集合
     * @param operationPermissionCheck 注解
     * @param user                     用户信息
     * @return 是否有误
     */
    public ErrorCodeModel check(List<Long> ids, OperationPermissionCheck operationPermissionCheck, SecurityUserInfo user) {
        if (CollUtil.isEmpty(ids)) {
            return null;
        }

        // 新订单不进行数据校验处理
        if (ids.size() == 1 && BizCommonCheckUtils.isNewOrder(ids.get(0))) {
            return null;
        }

        return check(ids, operationPermissionCheck.objClass(), operationPermissionCheck.cascadePeopleFields(),
                operationPermissionCheck.currentPeopleFields(), user);
    }

    /**
     * 校验是否可以调整信息（供无法通过注解传递主键集合的场景调用，如方法内动态查询出的关联单据）
     *
     * @param ids                 主键id集合
     * @param objClass            实体表的类
     * @param cascadePeopleFields 级联人查询字段
     * @param currentPeopleFields 当前人查询字段
     * @param user                用户信息
     * @return 是否有误
     */
    public ErrorCodeModel check(List<Long> ids, Class<?> objClass, String[] cascadePeopleFields,
                                String[] currentPeopleFields, SecurityUserInfo user) {
        if (CollUtil.isEmpty(ids)) {
            return null;
        }

        Class<?> clazz = objClass;
        String tableName = ReflectionCache.getTableName(clazz);
        String primaryKeyName = ReflectionCache.getFieldNamesWithColumnNames(clazz);

        log.info("tableName:{}, primaryKeyName:{}, cascadePeopleFields:{}, currentPeopleFields:{}",
                tableName, primaryKeyName, cascadePeopleFields, currentPeopleFields);

        Set<Long> userIdList = userAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        userIdList.add(user.getUserId());
        userIdList.add(CommonConstants.SYSTEM_BY);

        // 组装查询数据
        OperationPermissionCheckReqVo reqVo = new OperationPermissionCheckReqVo();
        reqVo.setTableName(tableName);
        reqVo.setPrimaryKeyName(primaryKeyName);
        reqVo.setOrderIdlist(ids);
        List<String> peopleFieldList = new ArrayList<>(List.of(cascadePeopleFields));
        if (ReflectionUtil.hasTableField(clazz, "followerId")) {
            peopleFieldList.add("follower_id");
        }
        reqVo.setCascadePeopleFieldList(peopleFieldList);
        reqVo.setCurrentPeopleFieldList(Arrays.asList(currentPeopleFields));
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserIdsPermission(userIdList.stream().toList());
        reqVo.setUserId(user.getUserId());

        // 查询数量
        Integer count = operationPermissionCheckMapper.countData(reqVo);
        if (count != ids.size()) {
            return BusinessCenterErrorCode.BIZ_ORDER_OPERATION_PERMISSION_ERROR;
        }
        return null;
    }
}
