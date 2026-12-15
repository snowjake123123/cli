package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 生成报关委托书入参对象
 *
 * @author jiangzc
 * @since 2023-06-03
 */
@Getter
@Setter
@ToString
@ApiModel("生成报关委托书入参对象")
public class WmsDeclarationElementsGenerateVo {

    @ApiModelProperty("单据类型，自动获取当前单据名称")
    private String billType;
    /**
     * 源报关合同id
     */
    @ApiModelProperty("源报关合同id")
    private Long sourceContractId;
    /**
     * 源报关合同编号
     */
    @ApiModelProperty("源报关编号")
    private String sourceContractCode;

    @ApiModelProperty("合同编号")
    private String contractNo;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 客户所在国家
     */
    @ApiModelProperty("客户所在国家")
    private String customerCountryName;
    /**
     * 联系人id
     */
    @ApiModelProperty("联系人id")
    private Long contactId;
    /**
     * 联系人
     */
    @ApiModelProperty("联系人")
    private String contactName;
    /**
     * 联系人电话
     */
    @ApiModelProperty("联系人电话")
    private String contactPhone;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;


}
