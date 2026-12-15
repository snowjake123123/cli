package com.huake.erp.business.vo.req.inq;

import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo.InqPurInquiryAppProductSaveVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * 创建独立手动新增单。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "创建独立手动新增单")
public class InqPurInquiryPersonalCreateReqVo {

    /**
     * 可选单据编号；为空时按采购询价编码规则生成。
     */
    @ApiModelProperty(value = "可选单据编号；为空时按采购询价编码规则生成")
    private String sheetCode;

    /**
     * 单据日期，默认上海当天。
     */
    @ApiModelProperty(value = "单据日期，默认上海当天")
    private LocalDate sheetDate;

    /**
     * 制单人，可选；缺省为当前授权主体，指定时必须是同租户、同组织的启用本人或递归下级。
     */
    @ApiModelProperty(value = "制单人，可选；缺省为当前授权主体，指定时必须是同租户、同组织的启用本人或递归下级")
    private Long preparedBy;

    /**
     * 本次创建的普通产品卡及其初始报价；手动新增单不接收需求数量卡片。
     */
    @ApiModelProperty(value = "普通产品卡及初始报价行；不接收需求数量卡片或推荐产品")
    @Size(max = 200)
    private List<@NotNull @Valid InqPurInquiryAppProductSaveVo> products;
}
