package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 转入库单入参信息
 *
 * @author kimi
 * @since 2023-04-03
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class WmsTransferOrderVo {

    @ApiModelProperty("源单id")
    private Long sourceBillId;

    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

}

