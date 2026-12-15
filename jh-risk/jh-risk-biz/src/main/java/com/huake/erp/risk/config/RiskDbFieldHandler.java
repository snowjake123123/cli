package com.huake.erp.risk.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Objects;

/**
 * jh-risk 专用 MyBatis-Plus 公共字段自动填充
 * <p>主服务依赖 common-config 中的 {@code DefaultDbFieldHandler}(MetaObjectHandler) 自动填充
 * BaseModel 的 deleteFlag/createTime/updateTime/createBy/updateBy/tenantId；但本服务启动类
 * {@code ErpRiskApplication} 仅扫描 {@code com.huake.erp.risk}，该 Bean 不会被注册，
 * 导致 risk_event 等表 INSERT 时 create_time/update_time 落库为 NULL、delete_flag 需代码显式置 0。</p>
 * <p>本类在风险服务自身包内提供等价填充，保持启动类扫描范围不变，避免把 common 包下
 * 消息监听器等组件一并带入。</p>
 *
 * @author workbuddy
 * @since 2026-08-07
 */
@Slf4j
@Component
public class RiskDbFieldHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        if (Objects.isNull(metaObject) || !(metaObject.getOriginalObject() instanceof BaseModel model)) {
            return;
        }
        // 逻辑删除字段：BaseModel.deleteFlag 标了 @TableLogic + fill=INSERT，DB 列为 NOT NULL
        model.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());

        Date now = new Date();
        if (Objects.isNull(model.getCreateTime())) {
            model.setCreateTime(now);
        }
        if (Objects.isNull(model.getUpdateTime())) {
            model.setUpdateTime(now);
        }
        if (Objects.isNull(model.getCreateBy()) || Objects.isNull(model.getUpdateBy()) || Objects.isNull(model.getTenantId())) {
            SimpleUserInfo userInfo = getOperatorUser();
            if (Objects.isNull(userInfo)) {
                return;
            }
            if (Objects.isNull(model.getTenantId())) {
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
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        if (Objects.isNull(metaObject) || !(metaObject.getOriginalObject() instanceof BaseModel model)) {
            return;
        }
        model.setUpdateTime(new Date());
        if (Objects.isNull(model.getUpdateBy())) {
            SimpleUserInfo userInfo = getOperatorUser();
            if (Objects.isNull(userInfo)) {
                return;
            }
            Long userId = Objects.nonNull(userInfo.getOriginalUserId()) ? userInfo.getOriginalUserId() : userInfo.getUserId();
            if (Objects.nonNull(userId)) {
                model.setUpdateBy(userId);
            }
        }
    }

    /**
     * 获取自动填充使用的用户信息，失败不抛出
     */
    private SimpleUserInfo getOperatorUser() {
        try {
            SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
            if (Objects.nonNull(simpleUser) && Objects.nonNull(simpleUser.getUserId())) {
                return simpleUser;
            }
        } catch (Exception e) {
            log.debug("获取风控填充用户信息失败", e);
        }
        return null;
    }

}
