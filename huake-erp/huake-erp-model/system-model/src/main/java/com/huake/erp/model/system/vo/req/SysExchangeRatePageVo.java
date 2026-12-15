package com.huake.erp.model.system.vo.req;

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
 * @author jiangzc
 * @since 2024-10-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@ApiModel("汇率分页查询入参")
public class SysExchangeRatePageVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 4211491124702829320L;

    @ApiModelProperty(value = "日期")
    private String date;

    public SysExchangeRatePageVo(String date) {
        this.date = date;
    }
}
