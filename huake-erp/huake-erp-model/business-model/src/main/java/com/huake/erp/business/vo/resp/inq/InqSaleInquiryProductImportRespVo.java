package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.model.system.vo.req.SysFileVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 销售询价单产品导入实体类
 *
 * @author heyangyang
 * @since 2026-01-26
 */

@Getter
@Setter
public class InqSaleInquiryProductImportRespVo extends InqSaleInquiryProductSpu implements Serializable {

    @ApiModelProperty("产品图片")
    private String pdMainPath;

    @ApiModelProperty("询价数量集合")
    private List<InqSaleInquiryPdCountRespVo> inquiryPdCountList;

    @ApiModelProperty("客户图片")
    private SysFileVo customerImg;
}
