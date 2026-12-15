package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 客户相关点评信息(crm_comment)实体类
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-29
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@TableName("crm_comment")
@ApiModel("客户相关点评信息实体类")
public class CrmComment extends BaseModel {

    private static final long serialVersionUID = -5050230961938201513L;
    /**
     * 点评id
     */
    @ApiModelProperty("点评id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @TableField("customer_id")
    private Long customerId;

    /**
     * 点评内容
     */
    @ApiModelProperty("点评内容")
    @TableField("comment_content")
    private String commentContent;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    @TableField(exist = false)
    private String createName;

    /**
     * 更新人姓名
     */
    @ApiModelProperty("更新人姓名")
    @TableField(exist = false)
    private String updateName;

}
