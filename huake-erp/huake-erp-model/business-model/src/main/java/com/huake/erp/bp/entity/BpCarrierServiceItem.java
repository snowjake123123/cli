package com.huake.erp.bp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * 承运商服务项目信息视图类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("承运商服务项目信息视图类")
@TableName("bp_carrier_service_item")
public class BpCarrierServiceItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 5100395019351458234L;

    @ApiModelProperty("服务项目id;主键")
    @TableId(value = "item_id", type = IdType.ASSIGN_ID)
    private Long itemId;

    @ApiModelProperty("承运商id")
    @TableField("carrier_id")
    private Long carrierId;

    @ApiModelProperty("服务项目名称")
    @TableField("service_name")
    private String serviceName;

    @ApiModelProperty("备注")
    @TableField("remarks")
    private String remarks;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField("create_time")
    private Date createTime;

    @ApiModelProperty("创建人")
    private String createName;


}
