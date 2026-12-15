package com.huake.erp.fms.customsgoods.vo.resp;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 货物报关单列表导出 VO（26 列，按 PRD R-16 列表字段顺序）。
 *
 * <p>列序由 {@code @ExcelProperty(index)} 声明（与导出模板/列表列序一一对应）；
 * 金额保持 BigDecimal 原值（Excel 通用格式显示，900 → 900、3182.59 → 3,182.59）；
 * 日期列 {@code @DateTimeFormat("yyyy/MM/dd")}（与列表展示一致）；
 * 单证原件为文案列（"未上传"/"N份"），由 service 依据聚合单元格转换。</p>
 *
 * <p>字段名与 {@link FmsTaxRefundCustomsGoodsPageRespVo} 保持同名（除文案列），
 * 便于 BeanUtil 同名拷贝。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-12
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsExportVo", description = "货物报关单列表导出")
public class FmsTaxRefundCustomsGoodsExportVo {

    @ApiModelProperty("报关单号")
    @ExcelProperty(value = "报关单号", index = 0)
    private String customsNo;

    @ApiModelProperty("合同协议号")
    @ExcelProperty(value = "合同协议号", index = 1)
    private String contractNo;

    @ApiModelProperty("申报批次（实时关联退税申报批次，无关联为 —）")
    @ExcelProperty(value = "申报批次", index = 2)
    private String taxRefundBatchNo;

    @ApiModelProperty("出口日期")
    @ExcelProperty(value = "出口日期", index = 3)
    @DateTimeFormat("yyyy/MM/dd")
    private Date exportDate;

    @ApiModelProperty("申报日期")
    @ExcelProperty(value = "申报日期", index = 4)
    @DateTimeFormat("yyyy/MM/dd")
    private Date declareDate;

    @ApiModelProperty("合计金额（单一=商品总价和+运保杂费，批量=0）")
    @ExcelProperty(value = "合计金额", index = 5)
    private BigDecimal totalAmount;

    @ApiModelProperty("币别")
    @ExcelProperty(value = "币别", index = 6)
    private String currency;

    @ApiModelProperty("商品项数")
    @ExcelProperty(value = "商品项数", index = 7)
    private Integer goodsCount;

    @ApiModelProperty("集装箱数")
    @ExcelProperty(value = "集装箱数", index = 8)
    private Integer containerCount;

    @ApiModelProperty("提运单号")
    @ExcelProperty(value = "提运单号", index = 9)
    private String billNo;

    @ApiModelProperty("运输方式")
    @ExcelProperty(value = "运输方式", index = 10)
    private String transportMode;

    @ApiModelProperty("运输工具名称")
    @ExcelProperty(value = "运输工具名称", index = 11)
    private String transportName;

    @ApiModelProperty("航次号")
    @ExcelProperty(value = "航次号", index = 12)
    private String voyageNo;

    @ApiModelProperty("监管方式")
    @ExcelProperty(value = "监管方式", index = 13)
    private String superviseMode;

    @ApiModelProperty("成交方式")
    @ExcelProperty(value = "成交方式", index = 14)
    private String dealMode;

    @ApiModelProperty("贸易国")
    @ExcelProperty(value = "贸易国", index = 15)
    private String tradeCountry;

    @ApiModelProperty("申报单位")
    @ExcelProperty(value = "申报单位", index = 16)
    private String declareUnit;

    @ApiModelProperty("境内收发货人")
    @ExcelProperty(value = "境内收发货人", index = 17)
    private String operateUnit;

    @ApiModelProperty("境外收发货人")
    @ExcelProperty(value = "境外收发货人", index = 18)
    private String overseasConsignor;

    @ApiModelProperty("报关状态")
    @ExcelProperty(value = "报关状态", index = 19)
    private String customsStatus;

    @ApiModelProperty("进出口标志")
    @ExcelProperty(value = "进出口标志", index = 20)
    private String ieFlag;

    @ApiModelProperty("申报地海关")
    @ExcelProperty(value = "申报地海关", index = 21)
    private String districtCustoms;

    @ApiModelProperty("备案号")
    @ExcelProperty(value = "备案号", index = 22)
    private String recordNo;

    @ApiModelProperty("单证原件（未上传 / N份）")
    @ExcelProperty(value = "单证原件", index = 23)
    private String originalsText;

    @ApiModelProperty("创建人")
    @ExcelProperty(value = "创建人", index = 24)
    private String createName;

    @ApiModelProperty("创建时间")
    @ExcelProperty(value = "创建时间", index = 25)
    @DateTimeFormat("yyyy/MM/dd")
    private Date createTime;
}
