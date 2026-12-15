package com.huake.erp.model.edm.vo;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author jiangzc
 * @since 2024-09-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BomEnquiryHandoverRecordsPageReqVo", description = "询盘记录分配记录查询 对象")
public class BomEnquiryHandoverRecordsPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -3879025850504095856L;

    @ApiModelProperty(value = "询盘id")
    private Long enquiryId;
}
