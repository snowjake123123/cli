package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.product.entity.PdPackage;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 询价单包裹信息返回调整
 *
 * @author heyangyang
 * @since 2026-09-09
 */

@Getter
@lombok.Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class InqPdPackageRespVo extends PdPackage implements Serializable {

    @ApiModelProperty("是否选中 true 选中 false未选中")
    private Boolean select;

}
