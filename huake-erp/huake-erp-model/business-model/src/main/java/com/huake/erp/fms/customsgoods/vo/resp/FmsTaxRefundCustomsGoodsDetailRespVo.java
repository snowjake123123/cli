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
 * 货物报关单详情抽屉响应（基本信息 + 商品信息 + 集装箱信息三区）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsDetailRespVo", description = "货物报关单详情抽屉响应")
public class FmsTaxRefundCustomsGoodsDetailRespVo {

    @ApiModelProperty("基本信息区")
    private BasicInfo basic;

    @ApiModelProperty("商品信息区")
    private List<GoodsItem> items;

    @ApiModelProperty("集装箱信息区")
    private List<ContainerInfo> containers;

    @ApiModelProperty("单证原件附件列表（系统统一业务文件结构 BizFileResp：fileId 预览/下载、fileRealName 展示名、createName 上传人、createTime 上传时间）")
    private List<BizFileResp> originals;

    /**
     * 基本信息（表 4-3 全部 25 字段 + 单证原件附件胶囊列表）。
     */
    @Getter
    @Setter
    public static class BasicInfo {

        @ApiModelProperty("报关单号")
        private String customsNo;

        @ApiModelProperty("统一编号")
        private String unifiedNo;

        @ApiModelProperty("合同协议号")
        private String contractNo;

        @ApiModelProperty("进/出口日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date exportDate;

        @ApiModelProperty("申报日期，批量导入为空展示 —")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date declareDate;

        @ApiModelProperty("报关状态：暂存/放行/结关等海关状态")
        private String customsStatus;

        @ApiModelProperty("进出口标志：E-出口，I-进口")
        private String ieFlag;

        @ApiModelProperty("监管方式，字典转译展示")
        private String superviseMode;

        @ApiModelProperty("运输方式，字典转译展示")
        private String transportMode;

        @ApiModelProperty("运输工具名称")
        private String transportName;

        @ApiModelProperty("航次号")
        private String voyageNo;

        @ApiModelProperty("提运单号")
        private String billNo;

        @ApiModelProperty("成交方式，如 CIF/C&F/FOB")
        private String dealMode;

        @ApiModelProperty("贸易国（地区）")
        private String tradeCountry;

        @ApiModelProperty("申报地海关")
        private String districtCustoms;

        @ApiModelProperty("境内收发货人")
        private String operateUnit;

        @ApiModelProperty("境外收发货人")
        private String overseasConsignor;

        @ApiModelProperty("申报单位名称")
        private String declareUnit;

        @ApiModelProperty("征免性质，如 101 一般征税")
        private String levyType;

        @ApiModelProperty("经停港/指运港")
        private String loadingPort;

        @ApiModelProperty("备案号，无值展示 —")
        private String recordNo;

        @ApiModelProperty("件数")
        private Integer packages;

        @ApiModelProperty("包装种类（海关两位代码）")
        private String packagingType;

        @ApiModelProperty("包装种类名称")
        private String packagingTypeName;

        @ApiModelProperty("毛重(KG)，千分位展示")
        private BigDecimal grossWeight;

        @ApiModelProperty("净重(KG)，千分位展示")
        private BigDecimal netWeight;

        @ApiModelProperty("运费数值（单一导入；格式非法警示并按0入库，未填/批量导入展示 —）")
        private BigDecimal freightValue;

        @ApiModelProperty("保费数值（单一导入；格式非法警示并按0入库，未填/批量导入展示 —）")
        private BigDecimal insuranceValue;

        @ApiModelProperty("杂费数值（单一导入；格式非法警示并按0入库，未填/批量导入展示 —）")
        private BigDecimal otherChargeValue;

        @ApiModelProperty("备注")
        private String remark;

    }

    /**
     * 商品信息（表 4-4 的 14 字段 + 单一导入新增法定第二数量/法定第二计量单位/征免方式，共 17 字段）。
     */
    @Getter
    @Setter
    public static class GoodsItem {

        @ApiModelProperty("项号，商品行序号")
        private Integer lineNo;

        @ApiModelProperty("商品编号，海关 HS 编码 10 位")
        private String goodsCode;

        @ApiModelProperty("商品名称")
        private String goodsName;

        @ApiModelProperty("规格型号")
        private String specModel;

        @ApiModelProperty("成交数量，千分位展示")
        private BigDecimal qty;

        @ApiModelProperty("成交计量单位，字典转译展示")
        private String unit;

        @ApiModelProperty("单价，最多 4 位小数展示")
        private BigDecimal unitPrice;

        @ApiModelProperty("总价，千分位 2 位小数展示")
        private BigDecimal totalPrice;

        @ApiModelProperty("币制，3 位代码如 USD/EUR")
        private String currency;

        @ApiModelProperty("法定第一数量")
        private BigDecimal legalQty;

        @ApiModelProperty("法定第一计量单位，字典转译展示")
        private String legalUnit;

        @ApiModelProperty("法定第二数量（格式非法警示并按0入库，未填展示 —）")
        private BigDecimal legalSecondQty;

        @ApiModelProperty("法定第二计量单位，字典转译展示")
        private String legalSecondUnit;

        @ApiModelProperty("征免方式（商品行，如照章征税）")
        private String levyMode;

        @ApiModelProperty("最终目的国（地区）")
        private String destCountry;

        @ApiModelProperty("原产国（地区）")
        private String originCountry;

        @ApiModelProperty("境内目的地/境内货源地")
        private String domesticSource;
    }

    /**
     * 集装箱信息（表 4-5 全部 6 字段）。
     */
    @Getter
    @Setter
    public static class ContainerInfo {

        @ApiModelProperty("集装箱号，≤11 位箱号")
        private String containerNo;

        @ApiModelProperty("规格尺寸，2 位代码如 11：20 英尺")
        private String spec;

        @ApiModelProperty("集装箱自重(KG)，千分位展示")
        private BigDecimal weightKg;

        @ApiModelProperty("拼箱标识：1-整箱，2-拼箱")
        private Integer lclFlag;

        @ApiModelProperty("商品项号关系，如 1 或 1-3")
        private String itemRelation;

        @ApiModelProperty("备注")
        private String remark;
    }

}
