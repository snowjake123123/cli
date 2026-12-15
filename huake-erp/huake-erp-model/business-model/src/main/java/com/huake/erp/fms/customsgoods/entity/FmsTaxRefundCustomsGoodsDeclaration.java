package com.huake.erp.fms.customsgoods.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import javax.validation.constraints.Digits;
import javax.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 货物报关单表头。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@TableName("fms_tax_refund_customs_goods_declaration")
public class FmsTaxRefundCustomsGoodsDeclaration extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("报关单号")
    @Size(max = 32, message = "「报关单号」不能超过 32 字符")
    private String customsNo;

    @ApiModelProperty("统一编号")
    @Size(max = 32, message = "「统一编号」不能超过 32 字符")
    private String unifiedNo;

    @ApiModelProperty("合同协议号")
    @Size(max = 64, message = "「合同协议号」不能超过 64 字符")
    private String contractNo;

    @ApiModelProperty("出口日期")
    private Date exportDate;

    @ApiModelProperty("申报日期")
    private Date declareDate;

    @ApiModelProperty("合计金额（单一导入=商品行总价求和+运费数值+保费数值+杂费数值；批量导入为0）")
    @Digits(integer = 13, fraction = 7, message = "「合计金额」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal totalAmount;

    @ApiModelProperty("运费数值（单一导入键值区；格式非法警示并按0入库，未填为空）")
    @Digits(integer = 13, fraction = 7, message = "「运费数值」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal freightValue;

    @ApiModelProperty("保费数值（单一导入键值区；格式非法警示并按0入库，未填为空）")
    @Digits(integer = 13, fraction = 7, message = "「保费数值」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal insuranceValue;

    @ApiModelProperty("杂费数值（单一导入键值区；格式非法警示并按0入库，未填为空）")
    @Digits(integer = 13, fraction = 7, message = "「杂费数值」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal otherChargeValue;

    @ApiModelProperty("币别")
    @Size(max = 16, message = "「币别」不能超过 16 字符")
    private String currency;

    @ApiModelProperty("币别基础资料ID（m_base_data.base_data_id，baseDataType=Currency；单一导入商品行币别一致时回填，不一致/批量导入置空）")
    private Long currencyId;

    @ApiModelProperty("商品项数")
    private Integer goodsCount;

    @ApiModelProperty("集装箱数")
    private Integer containerCount;

    @ApiModelProperty("提运单号")
    @Size(max = 32, message = "「提运单号」不能超过 32 字符")
    private String billNo;

    @ApiModelProperty("运输方式")
    @Size(max = 16, message = "「运输方式」不能超过 16 字符")
    private String transportMode;

    @ApiModelProperty("运输工具名称")
    @Size(max = 128, message = "「运输工具名称」不能超过 128 字符")
    private String transportName;

    @ApiModelProperty("航次号")
    @Size(max = 32, message = "「航次号」不能超过 32 字符")
    private String voyageNo;

    @ApiModelProperty("监管方式")
    @Size(max = 16, message = "「监管方式」不能超过 16 字符")
    private String superviseMode;

    @ApiModelProperty("成交方式")
    @Size(max = 16, message = "「成交方式」不能超过 16 字符")
    private String dealMode;

    @ApiModelProperty("贸易国")
    @Size(max = 64, message = "「贸易国」不能超过 64 字符")
    private String tradeCountry;

    @ApiModelProperty("申报单位名称")
    @Size(max = 128, message = "「申报单位」不能超过 128 字符")
    private String declareUnit;

    @ApiModelProperty("境内收发货人")
    @Size(max = 128, message = "「境内收发货人」不能超过 128 字符")
    private String operateUnit;

    @ApiModelProperty("境外收发货人")
    @Size(max = 128, message = "「境外收发货人」不能超过 128 字符")
    private String overseasConsignor;

    @ApiModelProperty("报关状态")
    @Size(max = 16, message = "「报关状态」不能超过 16 字符")
    private String customsStatus;

    @ApiModelProperty("进出口标志：E出口、I进口")
    @Size(max = 8, message = "「进出口标志」不能超过 8 字符")
    private String ieFlag;

    @ApiModelProperty("申报地海关")
    @Size(max = 64, message = "「申报地海关」不能超过 64 字符")
    private String districtCustoms;

    @ApiModelProperty("备案号")
    @Size(max = 32, message = "「备案号」不能超过 32 字符")
    private String recordNo;

    @ApiModelProperty("经停港/指运港")
    @Size(max = 64, message = "「经停港/指运港」不能超过 64 字符")
    private String loadingPort;

    @ApiModelProperty("征免性质")
    @Size(max = 32, message = "「征免性质」不能超过 32 字符")
    private String levyType;

    @ApiModelProperty("件数")
    private Integer packages;

    @ApiModelProperty("包装种类（海关两位代码）")
    private String packagingType;

    @ApiModelProperty("毛重(KG)")
    @Digits(integer = 13, fraction = 7, message = "「毛重(KG)」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal grossWeight;

    @ApiModelProperty("净重(KG)")
    @Digits(integer = 13, fraction = 7, message = "「净重(KG)」数值超出可存储范围（整数最多13位，小数最多7位）")
    private BigDecimal netWeight;

    @ApiModelProperty("备注")
    @Size(max = 500, message = "「备注」不能超过 500 字符")
    private String remark;

    @ApiModelProperty("数据归属导入批次ID")
    private Long batchId;

    @ApiModelProperty("导入来源：1批量导入、2单一导入")
    private Integer importSource;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
