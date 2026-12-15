package com.huake.erp.common.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.model.SysTenant;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Objects;

/**
 * @author xiaokang
 * @since 2022-12-07
 */
@Slf4j
@Component
public class DefaultDbFieldHandler implements MetaObjectHandler {

    /**
     * 数据库新增 字段自动填充
     *
     * @param metaObject 元数据
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        if (Objects.nonNull(metaObject) && metaObject.getOriginalObject() instanceof BaseModel model) {
            model.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());

            Date current = new Date();
            if (Objects.isNull(model.getCreateTime())) {
                model.setCreateTime(current);
            }
            if (Objects.isNull(model.getUpdateTime())) {
                model.setUpdateTime(current);
            }
            if (Objects.isNull(model.getCreateBy()) || Objects.isNull(model.getUpdateBy()) || Objects.isNull(model.getTenantId())) {
                SimpleUserInfo userInfo = getOperatorFillUser("新增数据填充");
                if (Objects.isNull(userInfo)) {
                    return;
                }
                if (!(model instanceof SysTenant || model.getTenantId() != null)) {
                    model.setTenantId(userInfo.getTenantId());
                }
                Long userId = Objects.nonNull(userInfo.getOriginalUserId()) ? userInfo.getOriginalUserId() : userInfo.getUserId();
                if (Objects.nonNull(userId) && Objects.isNull(model.getCreateBy())) {
                    model.setCreateBy(userId);
                }
                if (Objects.nonNull(userId) && Objects.isNull(model.getUpdateBy())) {
                    model.setUpdateBy(userId);
                }
                // 切换用户场景下，createName 使用原始用户姓名，与 createBy 保持一致
                String realName = Objects.nonNull(userInfo.getOriginalRealName()) ? userInfo.getOriginalRealName() : userInfo.getRealName();
                if (Objects.nonNull(realName) && Objects.isNull(model.getCreateName())) {
                    model.setCreateName(realName);
                }
            }
        } else if (Objects.nonNull(metaObject)) {
            fillInsertFields(metaObject);
        }
    }

    /**
     * 数据库修改 字段自动填充
     *
     * @param metaObject 元数据
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        if (Objects.nonNull(metaObject) && metaObject.getOriginalObject() instanceof BaseModel model) {
            Date current = new Date();
            model.setUpdateTime(current);
            if (Objects.isNull(model.getUpdateBy())) {
                SimpleUserInfo userInfo = getOperatorFillUser("更新数据填充");
                if (Objects.isNull(userInfo)) {
                    return;
                }
                Long userId = Objects.nonNull(userInfo.getOriginalUserId()) ? userInfo.getOriginalUserId() : userInfo.getUserId();
                if (Objects.nonNull(userId)) {
                    model.setUpdateBy(userId);
                }
            }
        } else if (Objects.nonNull(metaObject)) {
            fillUpdateFields(metaObject);
        }
    }

    /**
     * 非 BaseModel 实体按字段名兜底填充
     */
    private void fillInsertFields(MetaObject metaObject) {
        Date current = new Date();
        fillFieldIfAbsent(metaObject, "deleteFlag", NormalDeleteEnum.NORMAL.getKey());
        fillFieldIfAbsent(metaObject, "createTime", current);
        fillFieldIfAbsent(metaObject, "updateTime", current);

        if (!hasAnyNullField(metaObject, "createBy", "updateBy", "tenantId")) {
            return;
        }

        SimpleUserInfo userInfo = getOperatorFillUser("新增数据填充");
        if (Objects.isNull(userInfo)) {
            return;
        }

        if (!isTenantEntity(metaObject.getOriginalObject())) {
            fillFieldIfAbsent(metaObject, "tenantId", userInfo.getTenantId());
        }

        Long userId = Objects.nonNull(userInfo.getOriginalUserId()) ? userInfo.getOriginalUserId() : userInfo.getUserId();
        fillFieldIfAbsent(metaObject, "createBy", userId);
        fillFieldIfAbsent(metaObject, "updateBy", userId);
        // 切换用户场景下，createName 使用原始用户姓名
        String realName = Objects.nonNull(userInfo.getOriginalRealName()) ? userInfo.getOriginalRealName() : userInfo.getRealName();
        fillFieldIfAbsent(metaObject, "createName", realName);
    }

    /**
     * 非 BaseModel 实体按字段名兜底填充
     */
    private void fillUpdateFields(MetaObject metaObject) {
        if (containsField(metaObject, "updateTime")) {
            this.setFieldValByName("updateTime", new Date(), metaObject);
        }

        if (!isFieldAbsent(metaObject, "updateBy")) {
            return;
        }

        SimpleUserInfo userInfo = getOperatorFillUser("更新数据填充");
        if (Objects.isNull(userInfo)) {
            return;
        }

        Long userId = Objects.nonNull(userInfo.getOriginalUserId()) ? userInfo.getOriginalUserId() : userInfo.getUserId();
        if (Objects.nonNull(userId)) {
            fillFieldIfAbsent(metaObject, "updateBy", userId);
        }
    }

    /**
     * 使用 MyBatis-Plus 原生填充逻辑补默认值
     */
    private void fillFieldIfAbsent(MetaObject metaObject, String fieldName, Object fieldValue) {
        if (Objects.isNull(fieldValue) || !containsField(metaObject, fieldName)) {
            return;
        }
        this.fillStrategy(metaObject, fieldName, fieldValue);
    }

    /**
     * 判断字段是否存在且当前为空
     */
    private boolean isFieldAbsent(MetaObject metaObject, String fieldName) {
        return containsField(metaObject, fieldName)
                && Objects.isNull(this.getFieldValByName(fieldName, metaObject));
    }

    /**
     * 判断实体上是否包含当前字段
     */
    private boolean containsField(MetaObject metaObject, String fieldName) {
        return Objects.nonNull(metaObject) && (metaObject.hasGetter(fieldName) || metaObject.hasSetter(fieldName));
    }

    /**
     * 是否存在需要补充的公共字段
     */
    private boolean hasAnyNullField(MetaObject metaObject, String... fieldNames) {
        for (String fieldName : fieldNames) {
            if (isFieldAbsent(metaObject, fieldName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取自动填充使用的用户信息
     */
    private SimpleUserInfo getOperatorFillUser(String logPrefix) {
        try {
            SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
            if (Objects.nonNull(simpleUser) && Objects.nonNull(simpleUser.getUserId())) {
                return simpleUser;
            }
        } catch (Exception e) {
            log.debug("{}获取轻量用户信息失败", logPrefix, e);
        }

        try {
            SecurityUserInfo user = SecurityUtil.getUser();
            if (Objects.isNull(user)) {
                return null;
            }

            SecurityUserInfo originalUser = Objects.nonNull(user.getOriginalUser()) ? user.getOriginalUser() : user;
            if (Objects.isNull(originalUser.getUserId())) {
                return null;
            }

            SimpleUserInfo simpleUser = new SimpleUserInfo();
            simpleUser.setUserId(user.getUserId());
            simpleUser.setRealName(user.getRealName());
            simpleUser.setOriginalUserId(originalUser.getUserId());
            simpleUser.setOriginalRealName(originalUser.getRealName());
            simpleUser.setTenantId(originalUser.getTenantId());
            return simpleUser;
        } catch (Exception e) {
            log.debug("{}获取完整用户信息失败", logPrefix, e);
            return null;
        }
    }

    /**
     * 租户表本身不自动回填 tenantId
     */
    private boolean isTenantEntity(Object originalObject) {
        return Objects.nonNull(originalObject)
                && Objects.equals(originalObject.getClass().getSimpleName(), SysTenant.class.getSimpleName());
    }

}
