package com.huake.erp.asset.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
 * 资产档案详情/新增/复制响应（基本、管理、采购、财务四组字段平铺 + 分类名称 + 图片/合同附件）
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoResp", description = "资产档案详情/新增/复制响应")
public class AssetInfoResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("资产编号")
    private String billCode;

    @ApiModelProperty("资产名称")
    private String assetName;

    @ApiModelProperty("来源标准规格物品id")
    private Long standardItemId;

    @ApiModelProperty("标准品名")
    private String specName;

    @ApiModelProperty("规格型号")
    private String specModel;

    @ApiModelProperty("品牌")
    private String brand;

    @ApiModelProperty("制造厂商")
    private String manufacturer;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("库存数量（一物一卡=1，由逐件建档链路写入）")
    private Integer stockQty;

    @ApiModelProperty("资产分类id集合")
    private List<Long> categoryIds = new ArrayList<>();

    @ApiModelProperty("资产分类名称，单分类为全路径（一级/二级/三级），多分类以英文逗号分隔")
    private String categoryNames;

    @ApiModelProperty("资产权属 1自有 2租用 3借入")
    private Integer ownership;

    @ApiModelProperty("资产来源 1采购 2期初建账 3盘盈 4调入 5租入 6捐赠 7其他")
    private Integer sourceType;

    @ApiModelProperty("资产状态 1在库 2在用 3维修中 4已处置")
    private Integer assetStatus;

    @ApiModelProperty("归属组织名称")
    private String ownOrgName;

    @ApiModelProperty("归属部门id")
    private Long ownDeptId;

    @ApiModelProperty("归属部门名称")
    private String ownDeptName;

    @ApiModelProperty("使用人id")
    private Long useUserId;

    @ApiModelProperty("使用人名称")
    private String useUserName;

    @ApiModelProperty("使用部门id")
    private Long useDeptId;

    @ApiModelProperty("使用部门名称")
    private String useDeptName;

    @ApiModelProperty("领用人id")
    private Long receiveUserId;

    @ApiModelProperty("领用人名称")
    private String receiveUserName;

    @ApiModelProperty("领用部门id")
    private Long receiveDeptId;

    @ApiModelProperty("领用部门名称")
    private String receiveDeptName;

    @ApiModelProperty("存放地点")
    private String location;

    @ApiModelProperty("领用日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    @ApiModelProperty("预计归还日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectReturnDate;

    @ApiModelProperty("预计闲置时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectIdleDate;

    @ApiModelProperty("使用年限（年）")
    private Integer useYears;

    @ApiModelProperty("闲置原因")
    private String idleReason;

    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("保养周期 1每季度 2每半年 3每年 4无需保养")
    private Integer maintainCycle;

    @ApiModelProperty("年检/年审提醒日 MM-DD")
    private String annualCheckDate;

    @ApiModelProperty("是否购置保险")
    private Boolean insured;

    @ApiModelProperty("保险单号")
    private String insuranceNo;

    @ApiModelProperty("采购人id")
    private Long purchaseUserId;

    @ApiModelProperty("采购人名称")
    private String purchaseUserName;

    @ApiModelProperty("采购部门id")
    private Long purchaseDeptId;

    @ApiModelProperty("采购部门名称")
    private String purchaseDeptName;

    @ApiModelProperty("供应商id")
    private Long supplierId;

    @ApiModelProperty("供应商名称快照")
    private String supplierName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系方式")
    private String contactPhone;

    @ApiModelProperty("采购渠道 1电子商城 2实体渠道 3其他")
    private Integer purchaseChannel;

    @ApiModelProperty("采购方式 1公开招标 2邀请招标 3询比 4竞价 5谈判 6直接采购")
    private Integer purchaseMethod;

    @ApiModelProperty("采购单价")
    private BigDecimal purchasePrice;

    @ApiModelProperty("SN序列号")
    private String sn;

    @ApiModelProperty("出厂日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date factoryDate;

    @ApiModelProperty("购置日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date purchaseDate;

    @ApiModelProperty("原值")
    private BigDecimal originalValue;

    @ApiModelProperty("折旧（累计）")
    private BigDecimal depreciation;

    @ApiModelProperty("残值")
    private BigDecimal residualValue;

    @ApiModelProperty("净值")
    private BigDecimal netValue;

    @ApiModelProperty("来源资产采购单id（只读溯源）")
    private Long purchaseOrderId;

    @ApiModelProperty("来源资产入库单id（只读溯源）")
    private Long entryId;

    @ApiModelProperty("来源入库明细id（只读溯源）")
    private Long entryDetailId;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("资产图片附件（objType=204）")
    private List<BizFileResp> imageFileResps = new ArrayList<>();

    @ApiModelProperty("资产档案采购合同附件（objType=207）")
    private List<BizFileResp> contractFileResps = new ArrayList<>();
}
