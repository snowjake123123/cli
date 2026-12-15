package com.huake.erp.form.entity;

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
import lombok.experimental.Accessors;

import java.io.Serial;
import java.util.Date;

/**
 * 自定义表单申请表 Entity
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("sys_custom_form_apply")
@ApiModel(value = "SysCustomFormApply", description = "自定义表单申请表")
public class SysCustomFormApply extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键ID")
    private Long id;

    /**
     * 当前单据绑定的真实表单ID
     */
    @ApiModelProperty(value = "真实表单ID")
    private Long formId;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String code;

    /**
     * 表单名称
     */
    @ApiModelProperty(value = "表单名称")
    private String formName;

    /**
     * 当前单据绑定的表单历史版本ID
     */
    @ApiModelProperty(value = "表单历史版本ID")
    private Long historyId;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    private Date billDate;

    /**
     * 单据状态 (1:未完成, 2:执行中, 3:已完成)
     * @see com.huake.erp.business.enums.BizOrderStatusEnum
     */
    @ApiModelProperty(value = "单据状态 (1:未完成, 2:执行中, 3:已完成)")
    private Integer billStatus;

    /**
     * 审核状态 (0:未提交, 1:待审核, 2:审核通过, 3:审核驳回)
     */
    @TableField("flowState")
    @ApiModelProperty(value = "审核状态 (0:未提交, 1:待审核, 2:审核通过, 3:审核驳回)")
    private Integer flowState;

    /**
     * 申请人ID
     */
    @ApiModelProperty(value = "申请人ID")
    private Long preparedBy;

    /**
     * 申请人姓名，自动带出，用于列表展示与模糊查询
     */
    @ApiModelProperty(value = "申请人姓名，自动带出，用于列表展示与模糊查询")
    private String preparedName;

    /**
     * 申请人部门ID
     */
    @ApiModelProperty(value = "申请人部门ID")
    private Long deptId;

    /**
     * 申请人所属部门名称，自动带出，用于列表展示与模糊查询
     */
    @ApiModelProperty(value = "申请人所属部门名称，自动带出，用于列表展示与模糊查询")
    private String deptName;

    /**
     * 表单提交的纯键值对业务JSON数据
     */
    @ApiModelProperty(value = "表单提交的纯键值对业务JSON数据")
    private String formData;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID")
    private Long orgId;
}
