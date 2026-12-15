package com.huake.erp.model.system.entity;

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

/**
 * 单据打印设置
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("sys_print_bill_set_up")
@ApiModel(value = "SysPrintBillSetUp对象", description = "单据打印设置")
public class SysPrintBillSetUp extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
    * 单据打印设置id
    */
    @ApiModelProperty(value = "单据打印设置id")
    @TableId(value = "set_up_id", type = IdType.ASSIGN_ID)
    private Long setUpId;

    /**
    * 所属单据id
    */
    @ApiModelProperty(value = "所属单据id")
    @TableField("bill_id")
    private Long billId;

    /**
    * 用戶id
    */
    @ApiModelProperty(value = "用戶id")
    @TableField("user_id")
    private Long userId;

    /**
    * 语言类型 0 中文  1 英文
    */
    @ApiModelProperty(value = "语言类型 1 中文  2 英文")
    @TableField("template_language")
    private Integer templateLanguage;

    /**
     * 模板id
     */
    @ApiModelProperty(value = "模板id")
    @TableField("template_id")
    private Long templateId;

    /**
    * 纸张大小 1 A4纸
    */
    @ApiModelProperty(value = "纸张大小 1 A4纸")
    @TableField("print_paper")
    private Integer printPaper;

    /**
    * 字体
    */
    @ApiModelProperty(value = "字体")
    @TableField("font_size")
    private String fontSize;

    /**
    * 是否连续打印 1 连续打印 2 单页打印
    */
    @ApiModelProperty(value = "是否连续打印 1 连续打印 2 单页打印")
    @TableField("continue_print")
    private Integer continuePrint;

    /**
    * 关联附件 1 单据附件 2 产品关联文件 3 单据附件 + 产品关联文件
    */
    @ApiModelProperty(value = "关联附件 1 单据附件 2 产品关联文件 3 单据附件 + 产品关联文件")
    @TableField("attachment_type")
    private Integer attachmentType;

    /**
    * 组织ID
    */
    @ApiModelProperty(value = "组织ID")
    @TableField("org_id")
    private Long orgId;

    /**
    * 打印方向 1 竖排 2 横排
    */
    @ApiModelProperty(value = "打印方向 1 竖排 2 横排")
    @TableField("print_orientation")
    private Integer printOrientation;

}
