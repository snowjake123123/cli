package com.huake.erp.wms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 库存盘点单列表查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("库存盘点单列表查询参数实体类")
public class WmsInventoryCheckBillReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 2314830831341326113L;

    /**
     * 开始时间
     */
    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;
    /**
     * 结束时间
     */
    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;
    /**
     * 盘点单状态
     */
    @ApiModelProperty("盘点单状态")
    private List<Integer> checkState;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    private List<Integer> flowState;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id,前端忽略，限制列表查看范围使用")
    private Long orgId;

}
