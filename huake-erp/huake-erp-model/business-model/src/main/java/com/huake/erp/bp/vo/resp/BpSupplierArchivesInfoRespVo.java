package com.huake.erp.bp.vo.resp;

import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 供货商档案信息响应视图类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-01
 */
@Data
@ApiModel("供货商档案信息响应视图类")
public class BpSupplierArchivesInfoRespVo {

    /**
     * 供货商档案基础信息
     */
    @ApiModelProperty("供货商档案基础信息")
    private BpSupplierArchivesExtRespVo bpSupplierArchivesExtRespVo;

    /**
     * 供货商档案详细信息
     */
    @ApiModelProperty("供货商档案详细信息")
    private BpSupplierArchivesDetails bpSupplierArchivesDetails;

}
