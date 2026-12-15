package com.huake.erp.fms.customsgoods.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 货物报关单分页响应（26 列 + 创建人/创建时间默认隐藏列）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsPageRespVo", description = "货物报关单分页响应")
public class FmsTaxRefundCustomsGoodsPageRespVo {

    @ApiModelProperty("报关单主表 ID")
    private Long id;

    @ApiModelProperty("报关单号，海关 18 位编码")
    private String customsNo;

    @ApiModelProperty("合同协议号")
    private String contractNo;

    @ApiModelProperty("申报批次，按报关单号实时关联退税申报单批次表取数，多个批次按升序逗号分隔（如 202608001,202609002），无关联为 null 展示 —")
    private String taxRefundBatchNo;

    @ApiModelProperty("出口日期（批量模板进出口日期/单一模板进出口日期）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date exportDate;

    @ApiModelProperty("申报日期，仅单一导入提供，为 null 展示 —")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date declareDate;

    @ApiModelProperty("合计金额，单一导入按商品行总价求和，批量导入为 0 展示 —")
    private BigDecimal totalAmount;

    @ApiModelProperty("币别，取商品行币制汇总回填")
    private String currency;

    @ApiModelProperty("商品项数")
    private Integer goodsCount;

    @ApiModelProperty("集装箱数")
    private Integer containerCount;

    @ApiModelProperty("提运单号")
    private String billNo;

    @ApiModelProperty("运输方式，字典转译展示")
    private String transportMode;

    @ApiModelProperty("运输工具名称")
    private String transportName;

    @ApiModelProperty("航次号")
    private String voyageNo;

    @ApiModelProperty("监管方式，字典转译展示")
    private String superviseMode;

    @ApiModelProperty("成交方式，如 CIF/C&F/FOB")
    private String dealMode;

    @ApiModelProperty("贸易国（地区）")
    private String tradeCountry;

    @ApiModelProperty("申报单位名称")
    private String declareUnit;

    @ApiModelProperty("境内收发货人")
    private String operateUnit;

    @ApiModelProperty("境外收发货人")
    private String overseasConsignor;

    @ApiModelProperty("报关状态：暂存/放行/结关等海关状态")
    private String customsStatus;

    @ApiModelProperty("进出口标志：E-出口，I-进口，本模块仅出口")
    private String ieFlag;

    @ApiModelProperty("申报地海关")
    private String districtCustoms;

    @ApiModelProperty("备案号，无值展示 —")
    private String recordNo;

    @ApiModelProperty("创建人 ID，即最近一次导入的导入人，覆盖导入时改写为新批次导入人")
    private Long createBy;

    @ApiModelProperty("创建人名称，默认隐藏列")
    private String createName;

    @ApiModelProperty("创建时间，即最近一次导入时间，覆盖导入时改写，默认隐藏列")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("单证原件单元格信息")
    private OriginalCell originals;

    /**
     * 单证原件单元格。
     */
    @Getter
    @Setter
    public static class OriginalCell {

        @ApiModelProperty("上传状态：NONE-未上传，ONE-单份，MULTI-多份")
        private String status;

        @ApiModelProperty("原件份数")
        private Integer count;

        @ApiModelProperty("原件文件列表——与详情抽屉 originals 同构（BizFileResp：fileId 预览/下载、"
                + "fileRealName 展示名、fileStoragePath 存储路径、fileSize 大小、createTime 上传时间、"
                + "createName 上传人），列表/详情共用同一渲染与预览交互")
        private List<BizFileResp> files;
    }
}
