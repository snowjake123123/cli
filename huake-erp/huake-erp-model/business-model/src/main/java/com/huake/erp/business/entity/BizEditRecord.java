package com.huake.erp.business.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 业务修改记录表
 *
 * @author xiaokang
 * @since 2024-12-05
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "biz_edit_record")
@ApiModel(value = "BizEditRecord", description = "业务修改记录表-实体类")
public class BizEditRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 921466766511900403L;
    /**
     * 记录id
     */
    @ApiModelProperty("记录id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 被修改的数据id
     */
    @ApiModelProperty("被修改的数据id")
    private Long dataId;
    /**
     * 操作id
     */
    @ApiModelProperty("操作id")
    private Long operationId;
    /**
     * 板块名称
     */
    @ApiModelProperty("板块名称")
    private String plateName;
    /**
     * 数据编码
     */
    @ApiModelProperty("数据编码")
    private String dataCode;
    /**
     * 操作类型
     */
    @ApiModelProperty("操作类型")
    private String operateType;
    /**
     * 字段名称
     */
    @ApiModelProperty("字段名称")
    private String fieldName;
    /**
     * 修改前值
     */
    @ApiModelProperty("修改前值")
    private String beforeEdit;
    /**
     * 修改后值
     */
    @ApiModelProperty("修改后值")
    private String afterEdit;
    /**
     * 操作人
     */
    @ApiModelProperty("操作id")
    private Long operateBy;
    /**
     * 操作号码：工号或编码，产品要求先放工号
     */
    @ApiModelProperty("操作号码：工号或编码，产品要求先放工号")
    private String operateAccount;
    /**
     * 操作人名称
     */
    @ApiModelProperty("操作人名称")
    private String operateName;
    /**
     * 操作时间
     */
    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operateTime;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 字段类型
     */
    @ApiModelProperty("字段类型")
    private Integer fieldType;

}

