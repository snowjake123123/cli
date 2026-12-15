package com.huake.erp.model.workflow.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 流程中心-内置事件
 *
 * @author wangkai
 * @since 2023-07-05
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_hi_event")
@ApiModel(value = "PcsHiEvent", description = "流程中心-历史-内置事件 实体类")
public class PcsHiEvent implements Serializable {
    @Serial
    private static final long serialVersionUID = -74463708932022629L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程执行实例ID
     */
    private Long executionId;

    /**
     * 事件类型 0-拦截器，1-触发器
     */
    private Integer type;

    /**
     * 触发类型 0-审核通过回调，1-审核驳回回调，2-审核拒绝回调
     */
    private Integer triggerType;

    /**
     * spring依赖加载名 例：userService
     */
    private String beanName;

    /**
     * 类全名（含包名）例：com.huake.erp.model.business.UserService
     */
    private String className;

    /**
     * 业务方法名 例：isTimeOver
     */
    private String methodName;

    /**
     * 拦截器参数名 多个以','拼接
     */
    private String variables;

    /**
     * 租户Id
     */
    private Long tenantId;
}
