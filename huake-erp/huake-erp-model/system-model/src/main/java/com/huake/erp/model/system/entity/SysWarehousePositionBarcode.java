package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 仓库/仓位位置条码(warehouse_position_barcode)实体类。
 * <p>条码 = 对象类型前缀 + 业务编码（仓库前缀 WH/WN、仓位前缀 POS），CODE128 一维条码，只插不改；
 * 对象停用时条码置为停用，删除对象时同步物理删除条码。</p>
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "warehouse_position_barcode")
@ApiModel(value = "WarehousePositionBarcode", description = "仓库/仓位位置条码实体")
public class SysWarehousePositionBarcode extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    /**
     * 条码对象类型：1 仓库 2 仓位
     */
    @ApiModelProperty("条码对象类型: 1 仓库 2 仓位")
    private Integer objectType;

    /**
     * 仓库 ID 或仓位 ID
     */
    @ApiModelProperty("仓库 ID 或仓位 ID")
    private Long objectId;

    /**
     * 位置条码(CODE128)，记录存续期间组织内唯一，只插不改
     */
    @ApiModelProperty("位置条码(CODE128)，记录存续期间组织内唯一")
    private String barcode;

    /**
     * 条码承载的业务编码快照：仓库编码或仓位编码
     */
    @ApiModelProperty("条码承载的业务编码快照: 仓库编码或仓位编码")
    private String objectCode;

    /**
     * 生成方式：1 历史补齐 2 新增自动生成
     */
    @ApiModelProperty("生成方式: 1 历史补齐 2 新增自动生成")
    private Integer generateMode;

    /**
     * 状态：0 启用 1 停用
     */
    @ApiModelProperty("状态: 0 启用 1 停用")
    private Integer status;

    /**
     * 乐观锁版本
     */
    @Version
    @ApiModelProperty(value = "乐观锁版本", hidden = true)
    private Long version;

    /**
     * 组织id
     */
    @TableField(value = "org_id")
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;
}
