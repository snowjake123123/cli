package com.huake.erp.hr.vo.req.recruit;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import java.io.Serial;

/**
 * offer 模板搜索vo
 *
 * @author rex
 * @since 2025-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RecruitOfferTemplateSearchVo", description = "RecruitOfferTemplateSearchVo 对象")
public class RecruitOfferTemplateSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -5429394639663593144L;

    @ApiModelProperty("用户id")
    private Long userId;

}
