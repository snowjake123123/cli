package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 档案信息 分页查询参数
 *
 * @author xiaokang
 * @since 2023-09-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class CommonArchiveReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -1729256361283569L;

    @ApiModelProperty("档案类型 (BizSourceBillTypeEnum)58:客户档案 59:供货商 60:承运商 61:服务商")
    private Integer archivesType;

}
