package com.huake.erp.asset.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 资产档案列表行（顺序即导出固定列顺序）
 * <p>
 * 权属/状态/来源只回 code，文案由前端按语言翻译；导出那三列名称由后端在 exportAssetInfo 里按枚举描述补。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoListResp", description = "资产档案列表行")
public class AssetInfoListResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("资产编号")
    private String billCode;

    @ApiModelProperty("资产名称")
    private String assetName;

    @ApiModelProperty("资产分类id集合")
    private List<Long> categoryIds = new ArrayList<>();

    @ApiModelProperty("资产分类名称，只显示末级分类（父子同挂时父级不展示），多分类以英文逗号分隔")
    private String categoryNames;

    @ApiModelProperty("首个末级分类id（供领用/归还/处置单明细带出，无末级分类时为空）")
    private Long firstCategoryId;

    @ApiModelProperty("首个末级分类名称（只显示该分类自身，不拼父级路径）")
    private String firstCategoryName;

    @ApiModelProperty("资产权属 1自有 2租用 3借入")
    private Integer ownership;

    @ApiModelProperty("标准品名")
    private String specName;

    @ApiModelProperty("规格型号")
    private String specModel;

    @ApiModelProperty("品牌")
    private String brand;

    @ApiModelProperty("制造厂商")
    private String manufacturer;

    /**
     * 资产主档备注
     */
    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("资产状态 1在库 2在用 3维修中 4已处置")
    private Integer assetStatus;

    @ApiModelProperty("资产来源 1采购 2期初建账 3盘盈 4调入 5租入 6捐赠 7其他")
    private Integer sourceType;

    @ApiModelProperty("使用人id")
    private Long useUserId;

    @ApiModelProperty("使用人")
    private String useUserName;

    @ApiModelProperty("使用部门id")
    private Long useDeptId;

    @ApiModelProperty("使用部门")
    private String useDeptName;

    @ApiModelProperty("存放地点")
    private String location;

    @ApiModelProperty("领用日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("购置日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date purchaseDate;

    @ApiModelProperty("库存数量")
    private Integer stockQty;

    @ApiModelProperty("供应商")
    private String supplierName;

    @ApiModelProperty("采购单价")
    private BigDecimal purchasePrice;

    @ApiModelProperty("SN序列号")
    private String sn;

    @ApiModelProperty("原值")
    private BigDecimal originalValue;

    @ApiModelProperty("折旧")
    private BigDecimal depreciation;

    @ApiModelProperty("残值")
    private BigDecimal residualValue;

    @ApiModelProperty("净值")
    private BigDecimal netValue;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("归属部门（导出模板列）")
    private String ownDeptName;

    @ApiModelProperty("领用人（导出模板列）")
    private String receiveUserName;

    @ApiModelProperty("领用部门（导出模板列）")
    private String receiveDeptName;

    @ApiModelProperty("预计归还日期（导出模板列）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectReturnDate;

    @ApiModelProperty("使用年限（年，导出模板列）")
    private Integer useYears;

    @ApiModelProperty("预计闲置时间（导出模板列）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectIdleDate;

    @ApiModelProperty("闲置原因（导出模板列）")
    private String idleReason;

    @ApiModelProperty("保养周期 1每季度 2每半年 3每年 4无需保养（导出模板列）")
    private Integer maintainCycle;

    @ApiModelProperty("年检/年审提醒日 MM-dd（导出模板列）")
    private String annualCheckDate;

    @ApiModelProperty("出厂日期（导出模板列）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date factoryDate;
}
