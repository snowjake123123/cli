package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 报关单证查询入参
 *
 * @author jiangzc
 * @since 2023-05-27
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("报关单证分页查询入参")
public class WmsDeclarationContractPageQueryReq extends WmsDeclarationContractBaseQueryReq implements Serializable {

    @ApiModelProperty(value = "单据日期排序标记 0:降序，1:升序")
    private Integer documentDateSortMark;

    @ApiModelProperty(value = "交货日期排序标记 0:降序，1:升序")
    private Integer deliveryDateSortMark;

    @ApiModelProperty(value = "单据状态")
    private List<Integer> documentStatus;

    @ApiModelProperty(value = "制单人id")
    private List<Long> preparedIds;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    @ApiModelProperty(value = "源单类型")
    private List<Integer> sourceOrderTypes;

    @ApiModelProperty(value = "是否包含无源单类型")
    private Boolean hasNullSourceOrderType;

    @ApiModelProperty(value = "打印状态")
    private List<Integer> printStatus;

    @ApiModelProperty(value = "是否工厂直发,0非直发, 1直发")
    private List<Integer> factoryDirectList;

    private Boolean isFactoryDirect;

    @ApiModelProperty(value = "订单id列表")
    private List<Long> orderIdList;


}
