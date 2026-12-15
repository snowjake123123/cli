package com.huake.erp.pm.entity;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.wms.vo.resp.WmsIbdPdVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * 委外入库单和产品的关联表(PmOutsourcingEntryProduct)实体类
 *
 * @author kimi
 * @since 2025-07-10
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "pm_outsourcing_entry_product")
@ApiModel(value = "PmOutsourcingEntryProduct", description = "委外入库单和产品的关联表-实体类")
public class PmOutsourcingEntryProduct extends BizCommonSkuSnapshotVo {

    @Serial
    private static final long serialVersionUID = -25191361461781252L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 单据id
     */
    @ApiModelProperty("单据id")
    private Long orderId;
    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    private Long warehouseId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    /**
     * 生产数量
     */
    @ApiModelProperty("生产数量")
    private BigDecimal productionNum;
    /**
     * 待入库
     */
    @ApiModelProperty("待入库")
    private BigDecimal unEntryCount;
    /**
     * 已入库数量
     */
    @ApiModelProperty("已入库数量")
    private BigDecimal entryInCount;
    /**
     * 入库数量
     */
    @ApiModelProperty("入库数量")
    private BigDecimal entryCount;
    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    private String warehouseName;
    /**
     * 到货数量
     */
    @ApiModelProperty("到货数量")
    private BigDecimal arrivalCount;
    /**
     * 合格数量
     */
    @ApiModelProperty("合格数量")
    private BigDecimal qualifiedNum;
    /**
     * 检验结果
     */
    @ApiModelProperty("检验结果")
    private Integer inspectionResult;
    /**
     * 冻结数量
     */
    @ApiModelProperty("冻结数量")
    private BigDecimal needFreezeNum = BigDecimal.ZERO;
    /**
     * 入库单价
     */
    @ApiModelProperty("入库单价")
    private BigDecimal entryUnitPrice;
    /**
     * 入库成本
     */
    @ApiModelProperty("入库成本")
    private BigDecimal entryCost;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("父委外入库产品行ID")
    private Long sourceEntryProductId;
    /**
     * WMS生成的系统批次号，当前阶段仅作为预留字段。
     */
    @ApiModelProperty("系统批次号")
    private String systemBatchNo;
    /**
     * 币种id
     */
    @ApiModelProperty("币种id")
    private Long currencyId;
    /**
     * 币种名称
     */
    @ApiModelProperty("币种名称")
    private String currencyName;
    /**
     * 仓位选择集合
     */
    @ApiModelProperty("仓位选择集合")
    @TableField(exist = false)
    @Valid
    private List<PmOutsourcingEntryPositionSel> positionSelList;
    
    @ApiModelProperty(value = "产品分类")
    @TableField(exist = false)
    private String categoryName;

    public String groupPdSkuPd() {
        return "" + super.getPdId() + super.getSkuPdId();
    }

    public WmsIbdPdVo buildEntryPd() {
        WmsIbdPdVo ibdPdVo = new WmsIbdPdVo();
        BeanUtil.copyProperties(this, ibdPdVo);
        ibdPdVo.setOrderNum(this.getProductionNum());
        ibdPdVo.setFreightSpaceList(this.getPositionSelList() == null ? null : this.getPositionSelList().stream()
                .map(position -> {
                    WmsIbdPdVo.WmsIbdPosSel positionVo = new WmsIbdPdVo.WmsIbdPosSel();
                    BeanUtil.copyProperties(position, positionVo);
                    positionVo.setFreightSpaceId(position.getPositionId());
                    return positionVo;
                }).toList());
        return ibdPdVo;
    }
}

