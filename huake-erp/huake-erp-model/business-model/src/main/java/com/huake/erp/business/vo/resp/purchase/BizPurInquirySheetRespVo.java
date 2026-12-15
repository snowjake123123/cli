package com.huake.erp.business.vo.resp.purchase;

import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetReceiveRespVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 采购询价单详情响应实体类
 *
 * @author xiaokang
 * @since 2025-02-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购询价单详情响应实体类")
public class BizPurInquirySheetRespVo extends BizPurInquirySheet {

    @Serial
    private static final long serialVersionUID = -2975933047884421606L;

    @ApiModelProperty("源订单状态 1-咨询中 3-已结束 -1已删除")
    private Integer sourceOrderStatus;

    @ApiModelProperty("参与人")
    private List<BizSaleInquirySheetReceiveRespVo> receivedByList;

    @ApiModelProperty("询价产品信息集合")
    private List<BizPurInquiryProductSpu> inquiryProductList;

    @ApiModelProperty(value = "附件信息")
    private List<BizFileResp> files;

    @ApiModelProperty("协作人名称")
    private String cooperationName;
}
