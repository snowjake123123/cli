package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * bom 辅料表
 *
 * @author heyangyang
 * @since 2025-07-02
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pd_bom_operation_record")
@ApiModel(value = "PdBomOperationRecord对象", description = "bom 操作记录")
public class PdBomOperationRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 修改记录id
    */
    @ApiModelProperty(value = "修改记录id")
    @TableId(value = "record_id", type = IdType.ASSIGN_ID)
    private Long recordId;

    /**
    * bom主键id
    */
    @ApiModelProperty(value = "bom主键id")
    @TableField("bom_id")
    private Long bomId;

    /**
    * 客户操作类型
    */
    @ApiModelProperty(value = "客户操作类型")
    @TableField("operation_type")
    private String operationType;

    /**
    * 操作说明
    */
    @ApiModelProperty(value = "操作说明")
    @TableField("operation_desc")
    private String operationDesc;

    /**
    * 创建人 id
    */
    @ApiModelProperty(value = "创建人 id")
    @TableField("create_by")
    private Long createBy;

    /**
    * 创建时间
    */
    @ApiModelProperty(value = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;


}
