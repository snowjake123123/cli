package com.huake.erp.business.vo.resp.inq;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.util.List;
import java.util.Date;

/**
 * 询价产品响应
 *
 * @author kimi
 * @since 2026-01-07
 **/
@Data
@ToString(callSuper = true)
@ApiModel(value = "InqPurInquiryProductDetailRespVo", description = "询价产品响应")
public class InqPurInquiryProductDetailRespVo extends InqPurInquiryProductSpuBaseVo {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "销售询价主产品id")
    private Long inquiryProductId;

    @ApiModelProperty(value = "销售询价单id")
    private Long saleInquiryId;

    @ApiModelProperty(value = "采购询价单id")
    private Long purInquiryId;

    /**
     * 手动新增单普通产品卡的持久化创建时间，Asia/Shanghai。
     */
    @ApiModelProperty(value = "手动新增单产品卡创建时间，yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "销售备注（限长300）")
    private String saleRemark;

    @ApiModelProperty(value = "是否报价（0：未报价，1：已报价，2：已失效）")
    private Integer isQuoted;

    @ApiModelProperty(value = "是否已询价（0：未询价，1：已询价）")
    private Boolean isInquired;

    @ApiModelProperty(value = "报价信息个数")
    private Integer quotationCount;

    @ApiModelProperty(value = "推荐产品个数")
    private Integer recommendProductCount;

    @ApiModelProperty(value = "产品数量信息")
    private List<InqSaleInquiryPdCount> pdCounts;

    @ApiModelProperty(value = "负责人")
    private List<InqPurInquiryDutyRelation> responsiblePersons;

    @ApiModelProperty(value = "采购推荐产品")
    private List<InqPurInquiryProductSpuRecommendDetailRespVO> recommendProducts;

    @ApiModelProperty("客户图片")
    private List<BizFileResp> customerImgFiles;

    /**
     * 是否包含合并成果：0否、1是。
     */
    @ApiModelProperty(value = "合并成果标记：0否、1是")
    private Integer mergeFlag;

    /**
     * 销售是否实际干预该卡：0否、1是。
     */
    @ApiModelProperty(value = "销售干预标记：0否、1是")
    private Integer saleIntervened;

    @Override
    public Long getId() {
        return inquiryProductId;
    }

    public Integer convertQuotationCount() {
        Integer count = NumberConstants.INTEGER_ZERO;
        if (CollUtil.isNotEmpty(super.getQuotationInfos())) {
            count = count + super.getQuotationInfos().size();
        }
        if (CollUtil.isNotEmpty(recommendProducts)) {
            count = count + recommendProducts.stream()
                    .map(InqPurInquiryProductSpuRecommendDetailRespVO::getQuotationInfos)
                    .filter(CollUtil::isNotEmpty)
                    .mapToInt(List::size)
                    .sum();
        }
        return count;
    }

    public Integer convertRecommendProductCount() {
        return CollUtil.isEmpty(recommendProducts) ? 0 : recommendProducts.size();
    }
}
