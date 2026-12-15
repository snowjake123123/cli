package com.huake.erp.co.entity;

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
 * @since 2024-04-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("co_conference_profile")
@ApiModel("会议配置信息表")
public class  CoConferenceProfile extends BaseModel {

    @Serial
    private static final long serialVersionUID = -6796502294745392824L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("info_type")
    @ApiModelProperty("信息类型;0：会议类型，1：会议地点")
    private Integer infoType;

    @TableField("info_name")
    @ApiModelProperty("信息名称")
    private String infoName;

    @TableField("seating_capacity")
    @ApiModelProperty("可容纳人数")
    private Integer seatingCapacity;

    @TableField("equipment")
    @ApiModelProperty("会议设备")
    private String equipment;

    @TableField("is_enable")
    @ApiModelProperty("是否启用")
    private Boolean enable;

    @TableField("is_initData")
    @ApiModelProperty("是否是初始化数据（此字段预留字段，暂无实际作用）")
    private Boolean initData;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    @TableField("create_name")
    private String createName;

}
