package com.huake.erp.bp.vo.resp;

import com.huake.erp.bp.entity.BpCategoryCorrelation;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.bp.entity.BpSupplierIndustry;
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
 * 供货商分类扩展信息响应视图类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货商分类扩展信息响应视图类")
public class BpSupplierArchivesExtRespVo extends BpSupplierArchivesBase {

    @Serial
    private static final long serialVersionUID = 4279367517406830408L;

    @ApiModelProperty("企业类型名称")
    private String companyTypeName;

    @ApiModelProperty("经营类型名称;1:生产型，2:贸易型，3:研发型，4:工贸一体")
    private String operateTypeName;

    @ApiModelProperty("纳税人资质名称;1:一般纳税人，2:小规模纳税人")
    private String taxpayerCertificationName;

    @ApiModelProperty("付款条件;0:按订单收款，1:指定日期收款, 2:按账期收款")
    private String paymentTerms;

    @ApiModelProperty("人员规模;1:0-20,  2:21-100,  3:101-300,  4:301以上")
    private String staffSizeStr;

    @ApiModelProperty("供货商分管人")
    private List<BpChargeUserRespVo> chargeUserList;

    @ApiModelProperty("供货商分类")
    private List<? extends BpCategoryCorrelation> categoryList;

    @ApiModelProperty("供货商主营行业")
    private List<? extends BpSupplierIndustry> supplierIndustryList;

    @ApiModelProperty("供货商档案详细信息")
    private BpSupplierArchivesDetails bpSupplierArchivesDetails;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty(value = "经营地址")
    private String businessAddress;


    @ApiModelProperty("资质信息")
    private List<BizFileResp> certificationFileResps;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> attachmentFileResps;
}
