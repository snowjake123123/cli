package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.business.entity.inq.InqSaleInquiry;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 销售询价单列表返参
 *
 * @author heyangyang
 * @since 2026-01-08
 */
@Getter
@Setter
@ToString
@ApiModel(value = "InqSaleInquiryPageRespVo", description = "销售询价单列表查询返参")
public class InqSaleInquiryPageRespVo extends InqSaleInquiry implements Serializable {

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("是否红旗")
    private Boolean redFlag;

    @ApiModelProperty("参与人名称")
    private String participantNames;

    @ApiModelProperty(value = "未读消息数")
    private Integer unreadMessageCount;

}
