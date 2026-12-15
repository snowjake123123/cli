package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Getter
@Setter
@TableName(value = "bom_enquiry_handover_record")
@ApiModel(description = "询盘管理交接记录实体类")
public class BomEnquiryHandoverRecord {

    @ApiModelProperty(value = "")
    private Long id;
    /**
     * 询盘管理id
     */
    @ApiModelProperty(value = "询盘管理id")
    private Long enquiryId;
    /**
     * 接受人id
     */
    @ApiModelProperty(value = "接受人id")
    private Long recipientId;
    /**
     * 接收人名称
     */
    @ApiModelProperty(value = "接收人名称")
    private String recipientName;

    @ApiModelProperty(value = "所属部门")
    private String recipientDeptName;
    /**
     * 分发人id
     */
    @ApiModelProperty(value = "分发人id")
    private Long dispenserId;
    /**
     * 分发人名称
     */
    @ApiModelProperty(value = "分发人名称")
    private String dispenserName;
    /**
     * 分发时间
     */
    @ApiModelProperty(value = "分发时间")
    private Date dispenserTime;
    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
