package com.huake.erp.form.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 自定义表单字段数据表 Entity
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("sys_custom_form_field_data")
@ApiModel(value = "SysCustomFormFieldData", description = "自定义表单字段数据表")
public class SysCustomFormFieldData extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键ID")
    private Long id;

    /**
     * 申请表id
     */
    @ApiModelProperty(value = "申请表id")
    private Long applyId;

    /**
     * 所属字段标识 (如: leave_days)
     */
    @ApiModelProperty(value = "所属字段标识 (如: leave_days)")
    private String fieldCode;

    /**
     * 字段名称
     */
    @ApiModelProperty(value = "字段名称")
    private String fieldName;

    /**
     * 文本类的值
     */
    @ApiModelProperty(value = "文本类的值")
    private String stringValue;

    /**
     * 数字类型/金额类型的值(支持计算)
     */
    @ApiModelProperty(value = "数字类型/金额类型的值(支持计算)")
    private BigDecimal numberValue;

    /**
     * 日期类型的值(支持按时间范围筛选)
     */
    @ApiModelProperty(value = "日期类型的值(支持按时间范围筛选)")
    private Date dateValue;

    /**
     * 长文本(如多行输入框内容)
     */
    @ApiModelProperty(value = "长文本(如多行输入框内容)")
    private String textValue;

    /**
     * 修改次数版本号(1:首次提交, 2:被驳回后重新编辑等，用于记录每次提交的值历史)
     */
    @ApiModelProperty(value = "修改次数版本号(1:首次提交, 2:被驳回后重新编辑等，用于记录每次提交的值历史)")
    private Integer versionNo;

    /**
     * 组织机构ID
     */
    @ApiModelProperty(value = "组织机构ID")
    private Long orgId;
}
