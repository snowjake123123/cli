package com.huake.erp.wms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 拣配包装单详情反参
 *
 * @author jiangzc
 * @since 2023-05-04
 */

@Setter
@Getter
@ToString
@ApiModel("拣配包装单详情反参")
public class WmsMobilePackingDetailResp {

    @ApiModelProperty("基本信息")
    private WmsMobilePackingBase packingBase;

    @ApiModelProperty("产品信息")
    private List<WmsMobilePackingProductResp> products;

    @ApiModelProperty("包裹信息列表")
    private List<WmsPackingUpdateParcelGroup> parcels;


    @ApiModelProperty("唛头信息")
    private BizExportMarkVo logistics;

    @Getter
    @Setter
    public static class WmsMobilePackingBase {

        private Long packingId;
        /**
         * 单据编号
         */
        @ApiModelProperty("单据编号")
        private String billCode;
        /**
         * 单据日期
         */
        @ApiModelProperty("单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date billDate;
        /**
         * 单据状态 1 未完成 2执行中 3已完成 4已作废
         */
        @ApiModelProperty("单据状态 1 未完成 2执行中 3已完成 4已作废")
        private Integer billStatus;
        /**
         * 检验状态 0 跳过检验、1 免检、2 未检验、3 已送检、4 已检验
         */
        @ApiModelProperty("检验状态 0 跳过检验、1 免检、2 未检验、3 已送检、4 已检验")
        private Integer checkStatus;
        /**
         * 源单编号
         */
        @ApiModelProperty("源单编号")
        private String sourceOrderCode;
        /**
         * 源单类型
         */
        @ApiModelProperty("源单类型")
        private String purchaseTypeName;
        /**
         * 源制单人
         */
        @ApiModelProperty("源制单人")
        private Long sourcePreparedBy;
        /**
         * 源制单人名称
         */
        @ApiModelProperty("源制单人名称")
        private String sourcePreparedName;

        /**
         * 唛头相关销售订单id
         */
        @ApiModelProperty("唛头相关销售订单id")
        private Long markSourceOrderId;

        /**
         * 唛头相关销售订单类型
         */
        @ApiModelProperty("唛头相关销售订单类型")
        private Integer markSourceOrderType;

        /**
         * 订单备注
         */
        @ApiModelProperty("订单备注")
        private String remark;
        /**
         * 创建人
         */
        @ApiModelProperty("创建人")
        private Long createBy;
        @ApiModelProperty("创建人名称")
        private String createName;
        /**
         * 制单人
         */
        @ApiModelProperty("制单人")
        private Long preparedBy;
        /**
         * 制单人名称
         */
        @ApiModelProperty("制单人名称")
        private String preparedName;

        /**
         * 跟单员id
         */
        @ApiModelProperty("跟单员id")
        private Long followerId;

        /**
         * 跟单员名称
         */
        @ApiModelProperty("跟单员名称")
        private String followerName;

        /**
         * 组织id
         */
        @ApiModelProperty("组织id")
        private Long orgId;
        /**
         * 租户id
         */
        @ApiModelProperty("租户id")
        private Long tenantId;
        @ApiModelProperty(value = "冻结状态 false 未冻结，true 冻结")
        private Boolean orderFreezeStatus;
    }


    @Getter
    @Setter
    public static class WmsMobilePackingProductResp {

        @ApiModelProperty("主键id")
        private Long packingProductId;

        @ApiModelProperty("包装单id")
        private Long packingId;

        @ApiModelProperty("产品id")
        private Long pdId;

        @ApiModelProperty("产品编码")
        private String pdCode;

        @ApiModelProperty("产品缩略图")
        private String pdMainPath;

        @ApiModelProperty("产品中文名称")
        private String pdCnName;

        @ApiModelProperty("产品中文型号")
        private String pdCnModel;

        @ApiModelProperty("产品中文规格")
        private String specsCnName;

        @ApiModelProperty("订单数量")
        private Double orderNum;

        @ApiModelProperty("发货数量")
        private Double sendNum;

        @ApiModelProperty("合格数量")
        private Double qualifiedNum;

        @ApiModelProperty("包装数量")
        private Double packingNum;

        @ApiModelProperty("打包状态 0 未打包、1 部分打包 、2 已打包")
        private Integer packingStatus;

        @ApiModelProperty("包裹编号")
        private String parcelCode;

        @ApiModelProperty("销售订单编号")
        private String saleOrderCode;

        @ApiModelProperty("计量单位名称")
        private String meterUnitName;

        @ApiModelProperty(name = "产品包装快照id")
        private Long packageSnapshotId;

        @ApiModelProperty(value = "内装数量")
        private BigDecimal packageCount;

        @ApiModelProperty(value = "包装单位")
        private String packageUnit;
    }
}
