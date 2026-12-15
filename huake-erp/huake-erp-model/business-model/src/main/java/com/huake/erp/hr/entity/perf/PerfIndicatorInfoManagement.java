package com.huake.erp.hr.entity.perf;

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

import java.io.Serial;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-22
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("perf_indicator_info_management")
@ApiModel("指标信息管理")
public class PerfIndicatorInfoManagement extends BaseModel {

    @Serial
    private static final long serialVersionUID = 5089249035138230091L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("colour")
    @ApiModelProperty("标签颜色")
    private String colour;

    @TableField("description")
    @ApiModelProperty("信息值")
    private String description;

    @TableField("status")
    @ApiModelProperty("信息状态")
    private Boolean status;

    @TableField("type")
    @ApiModelProperty("信息类型")
    private Integer type;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

}
