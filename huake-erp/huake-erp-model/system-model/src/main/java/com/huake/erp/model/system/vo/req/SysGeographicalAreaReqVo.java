package com.huake.erp.model.system.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import java.io.Serial;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2023-01-04
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysGeographicalAreaReqVo", description = "国家地区列表查询参数")
public class SysGeographicalAreaReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 4468618704548643297L;

    @ApiModelProperty("层级")
    /*@NotNull(message = "对应层级不能为空")*/
    @Max(3)
    @Min(1)
    private String tier;

    @ApiModelProperty("层级对应id")
    /*@NotNull(message = "层级对应id不能为空")*/
    private Long tierId;

    @ApiModelProperty("国家id")
    private Long countryId;

    @ApiModelProperty("城市名称搜索 仅匹配城市中英文名称")
    private String cityKeyword;

    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeStart;

    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeEnd;

}
