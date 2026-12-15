package com.huake.erp.crm.vo.resp;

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
 * 客户档案TAB页-售后记录列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-02-01
 */
@Getter
@Setter
@ToString
@ApiModel("客户档案TAB页-售后记录列表响应实体类")
public class CrmAfterSalesRecordRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -109981030831213766L;

    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期", notes = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据类型")
    private Integer billType;

    @ApiModelProperty(value = "单据状态: 1-未完成 3-已完成")
    private Integer billStatus;

    @ApiModelProperty(value = "审核状态")
    private String flowState;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "联系人名称")
    private String contactName;

    @ApiModelProperty(value = "源单ID")
    private Long sourceBillId;

    @ApiModelProperty(value = "源单Code")
    private String sourceBillCode;

    @ApiModelProperty(value = "源单类型 12-内销订单 13-出口订单")
    private Integer sourceBillType;

    @ApiModelProperty(value = "源单类型名称")
    private String sourceBillTypeName;

}
