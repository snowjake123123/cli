package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 拣配包装分配成功后的 ERP 后处理记录。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@TableName("wms_packing_allocation_post_process")
public class WmsPackingAllocationPostProcess implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;
    private String operationId;
    private Long packingId;
    private Long packingProductId;
    private Integer status;
    private Integer retryCount;
    private String lastError;
    private Long createTime;
    private Long updateTime;
    private Long createBy;
    private Long updateBy;
    private Long orgId;
    private Long tenantId;
}
