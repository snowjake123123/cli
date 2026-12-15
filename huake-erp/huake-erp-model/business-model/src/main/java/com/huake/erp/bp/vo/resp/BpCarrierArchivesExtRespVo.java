package com.huake.erp.bp.vo.resp;

import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.entity.BpCarrierArchivesDetails;
import com.huake.erp.bp.entity.BpCategoryCorrelation;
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
 * 承运商扩展信息响应视图类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("承运商扩展信息响应视图类")
public class BpCarrierArchivesExtRespVo extends BpCarrierArchivesBase {
    @Serial
    private static final long serialVersionUID = 2798678306507994183L;

    @ApiModelProperty("付款条件;0:按订单收款，1:指定日期收款, 2:按账期收款")
    private String paymentTerms;

    @ApiModelProperty("承运商分管人")
    private List<BpChargeUserRespVo> chargeUserList;

    @ApiModelProperty("承运商分类")
    private List<? extends BpCategoryCorrelation> categoryList;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("承运商档案详细信息")
    private BpCarrierArchivesDetails carrierArchivesDetails;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileResps;

}
