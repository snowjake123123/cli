package com.huake.erp.model.workflow.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 定义-流程业务接口配置(PcsReBusiness)表实体类
 *
 * @author wangkai
 * @since 2023-03-02
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_re_biz_event")
@ApiModel(value = "PcsReBizEvent", description = "流程中心-定义-流程业务事件接口配置 实体类")
public class PcsReBizEvent implements Serializable {
    private static final long serialVersionUID = -74463708932022629L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "流程分类Id")
    private Long categoryId;

    @ApiModelProperty(value = "系统单据Id")
    @NotNull(message = "{NotNull.PcsReBizEvent.billId}")
    private Long billId;

    @ApiModelProperty(value = "系统单据名称")
    private String billName;

    @ApiModelProperty(value = "事件类型 0-拦截器执行，1-触发器执行")
    @NotNull(message = "{NotNull.PcsReBizEvent.type}")
    private Integer type;

    @ApiModelProperty(value = "名称")
    private String name;

    @ApiModelProperty(value = "描述")
    private String description;

    @ApiModelProperty(value = "spring依赖加载名 例：userService")
    private String beanName;

    @ApiModelProperty(value = "类全名（含包名）例：com.huake.erp.model.business.UserService")
    private String className;

    @ApiModelProperty(value = "业务方法名 例：isTimeOver")
    private String methodName;

    @ApiModelProperty(value = "参数对应的字段名，多个以','拼接，例：date,expireDate")
    private String variables;

    @ApiModelProperty(value = "是否可用")
    private Boolean isEnabled;
}
