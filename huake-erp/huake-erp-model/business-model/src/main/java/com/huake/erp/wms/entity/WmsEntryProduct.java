package com.huake.erp.wms.entity;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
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
 * 入库单和产品的关联表(WmsEntryProduct)实体类
 *
 * @author kimi
 * @since 2023-08-05
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "wms_entry_product")
@ApiModel(value = "WmsEntryProduct", description = "入库单和产品的关联表-实体类")
public class WmsEntryProduct extends BizCommonSkuSnapshotVo {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;
    /**
     * 主键id
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    /**
     * 单据id
     */
    @ApiModelProperty("单据id")
    private Long orderId;

    /**
     * 是否关联源单
     */
    @ApiModelProperty("是否关联源单")
    private Boolean isRelateSourceOrder;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("产品分类名称")
    @TableField(exist = false)
    private String categoryName;
    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;
    /**
     * 待入库
     */
    @ApiModelProperty("待入库")
    private BigDecimal unEntryCount;
    /**
     * 入库数量
     */
    @ApiModelProperty("入库数量")
    private BigDecimal warehouseEntryCount;

    @ApiModelProperty("需冻结数量")
    @TableField("need_freeze_num")
    private BigDecimal needFreezeNum = BigDecimal.ZERO;
    /**
     * WMS生成的系统批次号；当前ERP阶段审核前为空
     */
    @ApiModelProperty("系统批次号")
    private String systemBatchNo;
    /**
     * 到货数量
     */
    @ApiModelProperty("到货数量")
    private BigDecimal arrivalCount;
    /**
     * 币别id
     */
    @ApiModelProperty("币别id")
    private Long currencyId;
    /**
     * 币别名称
     */
    @ApiModelProperty("币别名称")
    private String currencyName;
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
     * 成本单价
     */
    @ApiModelProperty("成本单价")
    private BigDecimal costUnitPrice;
    /**
     * 成本货值
     */
    @ApiModelProperty("成本货值")
    private BigDecimal costValue;
    /**
     * 仓位选择集合
     */
    @ApiModelProperty("仓位选择集合")
    @TableField(exist = false)
    @Valid
    private List<WmsEntryPositionSel> freightSpaceList;

    @ApiModelProperty("入库单价")
    private BigDecimal entryUnitPrice;

    @ApiModelProperty("入库成本")
    private BigDecimal entryCost;

    @ApiModelProperty("出库单价")
    private BigDecimal outboundUnitPrice;

    @ApiModelProperty("出库成本")
    private BigDecimal outboundCost;

    @ApiModelProperty("仓库名称")
    @TableField(exist = false)
    private String warehouseName;
    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    @TableField(exist = false)
    private Long warehouseId;
    /**
     * 工厂发货单id
     */
    @ApiModelProperty("工厂发货单id")
    @TableField(exist = false)
    private Long noticeId;
    
    @ApiModelProperty(name = "产品包装快照id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long packageSnapshotId;
    
    @ApiModelProperty(value = "产品包装主键id")
    @TableField(exist = false)
    private Long pdPackageId;
    
    @ApiModelProperty(value = "包装方式")
    @TableField(exist = false)
    private String packageModes;

    @ApiModelProperty(value = "包装数量")
    @TableField(exist = false)
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    @TableField(exist = false)
    private String packageUnit;
    @TableField(exist = false)
    private Boolean isSnapshotOrder = false;
    
    @ApiModelProperty(value = "源单id")
    @TableField(exist = false)
    private Long sourceOrderId;

    @ApiModelProperty("父入库产品行ID")
    private Long sourceEntryProductId;
    public WmsIbdPdVo buildEntryPd() {
        WmsIbdPdVo ibdPdVo = new WmsIbdPdVo();
        BeanUtil.copyProperties(this, ibdPdVo);
        ibdPdVo.setEntryCount(this.getWarehouseEntryCount());
        if (this.getFreightSpaceList() != null) {
            ibdPdVo.setFreightSpaceList(this.getFreightSpaceList().stream().map(position -> {
                WmsIbdPdVo.WmsIbdPosSel positionVo = new WmsIbdPdVo.WmsIbdPosSel();
                BeanUtil.copyProperties(position, positionVo);
                // WmsIbdPosSel 是多种入库共用的旧库存 DTO，采购仓位字段在此显式适配。
                positionVo.setFreightSpaceId(position.getPositionId());
                return positionVo;
            }).toList());
        }
        return ibdPdVo;
    }

    public String groupPdSkuPd() {
        return "" + super.getPdId() + super.getSkuPdId();
    }

    public String getPurchaseSkuPdId() {
        return "" + getSourceOrderId() + getSkuPdId();
    }
}

