package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsBoxingParcelPd;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 装箱单修改对象入参
 *
 * @author jiangzc
 * @since 2023-06-02
 */
@Getter
@Setter
@ToString
@ApiModel("装箱单修改对象入参")
public class WmsBoxingOrderUpdateVo {

    @ApiModelProperty("装箱单id")
    @NotNull(message = "{NotNull.WmsBoxingOrderUpdateVo.boxingId}")
    private Long boxingId;

    @ApiModelProperty("备注")
    private String remark;

    /**
     * 打印模板
     */
    @ApiModelProperty(value = "打印模板")
    private Long printTemplate;
    /**
     * 打印模板名称
     */
    @ApiModelProperty(value = "打印模板名称")
    private String templateName;

    @ApiModelProperty("包装产品信息")
    private List<WmsBoxingParcelPd> parcelPds;


}
