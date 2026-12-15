package com.huake.erp.wms.vo.req;

import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 拣配包装单修改-包裹与产品关联对象
 *
 * @author jiangzc
 * @since 2023-05-06
 */
@Setter
@Getter
@ToString
@ApiModel("拣配包装单修改-包裹与产品关联对象")
public class WmsProductParcelGroupRelation implements Serializable {

    @Serial
    private static final long serialVersionUID = 4505859767027680688L;

    @ApiModelProperty("包裹内产品id")
    private Long packingProductId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("打包数量")
    private BigDecimal packingNum;

    @ApiModelProperty("工厂直发初始数量")
    @NoFormatBigDecimal
    private BigDecimal initNum;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品包装快照id")
    private String packageSnapshotId;

    @ApiModelProperty("产品包装数量")
    private BigDecimal packageCount;

    @ApiModelProperty("产品包装单位")
    private String packageUnit;

}
