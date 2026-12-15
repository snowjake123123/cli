package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 币别查询入参
 *
 * @author xiaokang
 * @since 2023-10-12
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@ApiModel("币别查询入参")
public class BizExchangeRateReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -7430103204944282220L;

    @ApiModelProperty(value = "日期")
    private String date;

    /**
     * @author xiaokang
     * @since 2023-10-12
     */
    public BizExchangeRateReqVo(String date) {
        this.date = date;
    }

}
