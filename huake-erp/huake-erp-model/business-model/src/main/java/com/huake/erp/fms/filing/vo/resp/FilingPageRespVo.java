package com.huake.erp.fms.filing.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.huake.erp.fms.filing.enums.FilingMaterialStatusEnum;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 退税备案库分页响应（18 列 + 创建人/创建时间默认隐藏列）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FilingPageRespVo", description = "退税备案库分页响应")
public class FilingPageRespVo {

    @ApiModelProperty("备案库主表 ID")
    private Long id;

    @ApiModelProperty("出口日期，按报关单号实时关联取数，无关联展示 —")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date exportDate;

    @ApiModelProperty("申报日期，按报关单号实时关联取数，无关联展示 —")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date declareDate;

    @ApiModelProperty("申报批次，实时关联退税申报单批次表取数，无关联展示 —")
    private String taxRefundBatchNo;

    @ApiModelProperty("报关单号，业务主键，逾期时前端显示红色「逾」")
    private String customsNo;

    @ApiModelProperty("合同协议号，实时关联取数")
    private String contractNo;

    @ApiModelProperty("关联销售单号，按报关单号关联电子报关单取数，未获取到为空")
    private String salesOrderNo;

    @ApiModelProperty("销售人员，电子报关单匹配快照")
    private String salesPerson;

    @ApiModelProperty("客户名称，电子报关单匹配快照")
    private String customerName;

    @ApiModelProperty("系统报关单，电子报关单 system_customs_no")
    private String systemCustomsNo;

    @ApiModelProperty("备案进度，8 类中全部上传类数/8，如 6/8")
    private String filingProgress;

    @ApiModelProperty("创建人姓名并集（货物报关单创建人 ∪ 退税申报单申报人），多人人名列表，默认隐藏列")
    private String createNames;

    @ApiModelProperty("创建时间，进入退税备案库的登记时间，默认隐藏列")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("是否逾期：当前日期 > 退税到账日期 + N 日/周/月且备案进度 <8/8，动态计算")
    private Boolean overdueFlag;

    @ApiModelProperty("销售合同")
    private final MaterialCell salesContract = new MaterialCell();

    @ApiModelProperty("采购合同")
    private final MaterialCell purchaseContract = new MaterialCell();

    @ApiModelProperty("进项发票")
    private final MaterialCell vatInvoice = new MaterialCell();

    @ApiModelProperty("报关单证")
    private final MaterialCell originals = new MaterialCell();

    @ApiModelProperty("收汇凭证")
    private final MaterialCell receipt = new MaterialCell();

    @ApiModelProperty("提运单")
    private final MaterialCell transportDoc = new MaterialCell();

    @ApiModelProperty("运单")
    private final MaterialCell waybill = new MaterialCell();

    @ApiModelProperty("退税申报表")
    private final MaterialCell refundSummary = new MaterialCell();

    public MaterialCell material(FilingMaterialTypeEnum type) {
        return switch (type) {
            case SALES_CONTRACT -> salesContract;
            case PURCHASE_CONTRACT -> purchaseContract;
            case VAT_INVOICE -> vatInvoice;
            case CUSTOMS_ORIGINAL -> originals;
            case RECEIPT_VOUCHER -> receipt;
            case TRANSPORT_DOC -> transportDoc;
            case WAYBILL -> waybill;
            case REFUND_SUMMARY -> refundSummary;
        };
    }

    @Getter
    @Setter
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MaterialCell {

        @ApiModelProperty(value = "资料状态：1 未上传，2 部分上传，3 已上传（合同为全部上传）",
                dataType = "int", allowableValues = "1,2,3")
        private FilingMaterialStatusEnum status = FilingMaterialStatusEnum.NONE;

        @ApiModelProperty("部分上传时已上传的订单行数")
        private Integer uploadedRowCount;

        @ApiModelProperty("部分上传时关联订单的总行数")
        private Integer totalRows;

        @ApiModelProperty("已上传多份时的附件份数")
        private Integer fileCount;

        @ApiModelProperty("已上传且只有一份时可直接预览的附件")
        private SingleFile singleFile;
    }

    public record SingleFile(Long fileId, String fileName, String filePath) {
    }
}
