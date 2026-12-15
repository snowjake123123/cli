package com.huake.erp.bp.vo.resp;

import com.huake.erp.bp.entity.BpCategoryCorrelation;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.entity.BpDealingsArchivesDetails;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 服务商扩展信息响应视图类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("服务商扩展信息响应视图类")
public class BpDealingsArchivesExtRespVo extends BpDealingsArchivesBase {
    @Serial
    private static final long serialVersionUID = 2798678306507994183L;

    @ApiModelProperty("付款条件;0:按订单收款，1:指定日期收款, 2:按账期收款")
    private String paymentTerms;

    @ApiModelProperty("服务商分管人")
    private List<BpChargeUserRespVo> chargeUserList;

    @ApiModelProperty("服务商分类")
    private List<? extends BpCategoryCorrelation> categoryList;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("服务商档案详细信息")
    private BpDealingsArchivesDetails dealingsArchivesDetails;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileResps;

}
