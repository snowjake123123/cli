package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-01
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货商查询参数实体类")
public class BpSupplierArchivesUsedBySkuReqVo extends PageVO {

    @ApiModelProperty("供货类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer skuSupplierType;
}
