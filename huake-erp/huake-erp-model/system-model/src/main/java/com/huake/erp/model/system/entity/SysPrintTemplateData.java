package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author wangkai
 * @since 2023-08-10
 */
@Data
@TableName(value = "sys_print_template_data")
@ApiModel(value = "sysPrintTemplateData", description = "打印模板-数据源")
public class SysPrintTemplateData implements Serializable {
    @Serial
    private static final long serialVersionUID = 6892950652244985338L;

    @TableId(value = "template_data_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("数据源ID")
    private Long templateDataId;

    @ApiModelProperty("数据源代码 同单据下唯一")
    private String dataCode;

    @ApiModelProperty("数据源名称")
    private String dataName;

    @ApiModelProperty("单据ID")
    private Long billId;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    @TableField(exist = false)
    private String createName;
}
