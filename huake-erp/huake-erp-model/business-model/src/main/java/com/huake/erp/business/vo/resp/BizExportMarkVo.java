package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

/**
 * 出口订单-相亲物流信息返回
 *
 * @author heyangyang
 * @since 2023-03-09
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizExportOrderLogisticsInformationVo对象", description = "出口订单物流信息")
public class BizExportMarkVo extends BizExportMark {

    private static final long serialVersionUID = -6834880501176419769L;

    /**
     * 正唛图片地址
     */
    @ApiModelProperty(value = "正唛图片地址")
    private BizFileResp frontMarkFilePath;

    /**
     * 侧唛图片地址
     */
    @ApiModelProperty(value = "侧唛图片地址")
    private BizFileResp sideMarkFilePath;

}
