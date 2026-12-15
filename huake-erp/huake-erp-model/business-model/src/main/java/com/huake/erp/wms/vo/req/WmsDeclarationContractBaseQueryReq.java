package com.huake.erp.wms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 报关单证查询入参
 *
 * @author jiangzc
 * @since 2023-05-27
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("报关单证基础查询入参")
public class WmsDeclarationContractBaseQueryReq extends PageVO {

    private static final long serialVersionUID = 3676071428628464417L;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

}
