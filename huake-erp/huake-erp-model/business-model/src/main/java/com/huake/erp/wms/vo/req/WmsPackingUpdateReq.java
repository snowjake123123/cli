package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 拣配包装单修改入参
 *
 * @author jiangzc
 * @since 2023-05-04
 */
@Setter
@Getter
@ToString
@ApiModel("拣配包装单修改入参")
public class WmsPackingUpdateReq {

    @Valid
    @NotNull(message = "{NotNull.WmsPackingUpdateReq.base}")
    @ApiModelProperty("修改基础信息")
    private PackingUpdateBase base;

    @ApiModelProperty("包裹信息列表")
    private List<WmsPackingUpdateParcelGroup> parcels;

    /**
     * 拣配包装单修改入参-基础信息
     *
     * @since 2023-05-04
     */
    @Setter
    @Getter
    @ToString
    @ApiModel("拣配包装单修改入参-基础信息")
    public static class PackingUpdateBase {

        @ApiModelProperty(value = "ID")
        @NotNull(message = "{NotNull.PackingUpdateBase.packingId}")
        private Long packingId;

        @ApiModelProperty("唛头相关销售订单id")
        private Long markSourceOrderId;

        @ApiModelProperty("唛头相关销售订单类型")
        private Integer markSourceOrderType;

        @ApiModelProperty("检验状态，送检或免检回写")
        private Integer checkStatus;

        @ApiModelProperty("订单备注")
        private String remark;

        @ApiModelProperty("跟单员id")
        private Long followerId;

        @ApiModelProperty("跟单员名称")
        private String followerName;

        @ApiModelProperty(value = "制单人")
        private Long preparedBy;

        @ApiModelProperty(value = "制单人名称")
        private String preparedName;
    }

}
