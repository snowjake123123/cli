package com.huake.erp.bp.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 承运商服务项目列表信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-06
 */
@Data
@ApiModel("承运商服务项目列表信息响应实体类")
public class BpCarrierServiceItemPageVo {

    /**
     * 项目id
     */
    @ApiModelProperty("项目id")
    private Long itemId;

    /**
     * 承运商id
     */
    @ApiModelProperty("承运商id")
    private Long carrierId;

    /**
     * 服务项目名称
     */
    @ApiModelProperty("服务项目名称")
    private String serviceName;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
