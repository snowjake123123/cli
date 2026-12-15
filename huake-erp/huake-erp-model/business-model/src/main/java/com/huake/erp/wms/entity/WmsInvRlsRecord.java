package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 库存-解冻记录(WmsInvRlsRecord)表实体类
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "wms_inv_rls_record")
@ApiModel(value = "WmsInvRlsRecord", description = "库存-解冻记录")
public class WmsInvRlsRecord extends WmsInvRecord {
    @Serial
    private static final long serialVersionUID = -85075958650405395L;

    @TableId(value = "rls_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long rlsId;

    @ApiModelProperty(value = "冻结记录ID")
    private Long frzId;

    @TableField(exist = false)
    private Boolean isNeedLock = false;
}

