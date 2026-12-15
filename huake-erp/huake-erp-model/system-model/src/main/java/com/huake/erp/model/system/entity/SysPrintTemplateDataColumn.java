package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-08-11
 */
@Data
@TableName(value = "sys_print_template_data_column")
@ApiModel(value = "sysPrintTemplateDataColumn", description = "打印模板-数据源字段")
public class SysPrintTemplateDataColumn implements Serializable {
    @Serial
    private static final long serialVersionUID = 3424179531943516380L;

    @TableId(value = "data column id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("数据源字段ID")
    private Long dataColumnId;

    @ApiModelProperty("上级字段ID")
    private Long parentId;

    @ApiModelProperty("所有上级字段 ','分割")
    private String parentIds;

    @ApiModelProperty("数据源ID")
    private Long dataId;

    @ApiModelProperty("前缀代码")
    private String prefixCode;

    @ApiModelProperty("字段代码")
    private String columnCode;

    @ApiModelProperty("字段名称")
    private String columnName;

    @ApiModelProperty("是否数组 true是 false否")
    private Boolean isArray;

    @ApiModelProperty("排序")
    private Integer sort;
}
