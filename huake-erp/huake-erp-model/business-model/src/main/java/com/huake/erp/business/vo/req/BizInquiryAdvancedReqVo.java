package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售询价单高级搜索条件实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-10
 */
@Getter
@Setter
@ToString
@ApiModel("销售询价单高级搜索条件实体类")
public class BizInquiryAdvancedReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5261880321250361114L;

    /**
     * 跟进状态
     */
    @ApiModelProperty("跟进状态")
    private Long traceStatus;
    /**
     * 客户等级
     */
    @ApiModelProperty("客户等级")
    private Integer customerLevel;
    /**
     * 客户类型
     */
    @ApiModelProperty("客户类型")
    private Integer customerType;

}
