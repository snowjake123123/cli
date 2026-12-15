package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * 退料入库单产品表(PmProductionReturnEntryProduct)实体类
 *
 * @author xiaokang
 * @since 2025-07-18 16:33:37
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "pm_production_return_entry_product")
@ApiModel(value = "PmProductionReturnEntryProduct", description = "退料入库单产品表-实体类")
public class PmProductionReturnEntryProduct extends BizCommonSkuSnapshotVo {

    @Serial
    private static final long serialVersionUID = -97444842189036060L;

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
     * spu快照ID
     */
    @ApiModelProperty("spu快照ID")
    private Long spuSnapshotId;
    /**
     * sku快照ID
     */
    @ApiModelProperty("sku快照ID")
    private Long skuSnapshotId;
    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    private Long warehouseId;
    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    private String warehouseName;
    /**
     * 退料数量
     */
    @ApiModelProperty("退料数量")
    private BigDecimal entryCount;
    /**
     * 冻结数量
     */
    @ApiModelProperty("冻结数量")
    private BigDecimal needFreezeNum;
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
     * 来源生产或委外物料行ID。
     *
     * <p>退料必须按来源物料行回写，不能再按产品和 SKU 汇总。</p>
     */
    @ApiModelProperty("来源物料行ID")
    @NotNull(message = "{NotNull.PmProductionReturnEntryProduct.sourceMaterialLineId}")
    private Long sourceMaterialLineId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;


    /**
     * 仓位选择集合
     *
     * <p>每条为“原出库批次 + 目标仓位 + 数量”仓位行，批次身份与快照在行上，
     * 保存/提交时服务端复核并覆写快照后落库。</p>
     */
    @ApiModelProperty("仓位选择集合")
    @TableField(exist = false)
    @Valid
    private List<PmProductionReturnEntryPositionSel> freightSpaceList;

    /**
     * 生成产品 ID 与 SKU 产品 ID 的拼接分组键。
     *
     * <p>与 release 分支 BizProductionMaterialRespVo 的分组键保持一致，
     * 用于退料产品行与来源物料行的匹配。</p>
     *
     * @return 分组键字符串
     */
    public String groupPdSkuPd() {
        return "" + super.getPdId() + super.getSkuPdId();
    }

}

