package com.huake.erp.model.workflow.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 部署-路由变量表实体类
 *
 * @author wangkai
 * @since 2023-02-23
 */
@Setter
@Getter
@ToString
@TableName(value = "pcs_de_variable")
@ApiModel(value = "PcsDeVariable", description = "流程中心-部署-路由变量 实体类")
public class PcsDeVariable implements Serializable {
    private static final long serialVersionUID = -14478087035342166L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "流程实例ID")
    private Long instId;

    @ApiModelProperty(value = "路由ID")
    private Long transitionId;

    @ApiModelProperty(value = "变量名")
    private String variable;

    @ApiModelProperty(value = "运算符 0:>=, 1:>,2:=,3:<,4:<=,5:包含,6不包含,7为空,8不为空")
    private Integer symbol;

    @ApiModelProperty(value = "数值")
    private String value;

    @ApiModelProperty(value = "显示文本，例：天数大于等于3")
    private String displayName;

    /**
     * 条件优先级，数值越大优先级越高
     */
    @ApiModelProperty(value = "条件优先级")
    private Integer priority;
}
