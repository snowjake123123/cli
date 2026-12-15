package com.huake.erp.model.edm.vo;

import com.huake.erp.model.system.vo.req.SysContactVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Getter
@Setter
public class BomEnquiryArchivesReqVo extends SysContactVo implements Serializable {


    @Serial
    private static final long serialVersionUID = 2511885089526923065L;

    @ApiModelProperty(value = "询盘id")
    private Long enquiryId;

}
