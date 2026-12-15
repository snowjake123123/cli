package com.huake.erp.wms.vo.req;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 库存操作记录 - 入参
 *
 * @author wangkai
 * @since 2023-04-06
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsInvQueryRecordReq", description = "库存操作记录 - 入参")
public class WmsInvQueryRecordReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 4928838570687276070L;

    @ApiModelProperty(value = "产品SKUID")
    private Long skuPdId;

    @ApiModelProperty(value = "仓库ID")
    private List<Long> whsIdList;

    @ApiModelProperty(value = "操作类型：1-入库，2-冻结，3-解冻，4-绑定，5-出库, 6-解绑")
    private List<Integer> typeList;

    @ApiModelProperty(value = "库存ID集合", hidden = true)
    @JsonIgnore
    private List<Long> invIdList;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty(hidden = true)
    private Boolean isExport = false;

    @ApiModelProperty(value = "是否查询全部")
    private Boolean searchAll;
}
