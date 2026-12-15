package com.huake.erp.wms.vo.resp.declaration;

import com.alibaba.fastjson2.annotation.JSONField;
import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-03-01
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class WmsDeclarationEntrustPrintResp extends PrintModel {

    @Serial
    private static final long serialVersionUID = -1450552547035683114L;

    private PrintInfo baseInfo;

    @Setter
    @Getter
    public static class PrintInfo {

        @ApiModelProperty("委托方")
        private String entrustingParty;

        @ApiModelProperty("货物名称")
        private String productStr;

        @ApiModelProperty("HS编码")
        private String HSCode;

        @ApiModelProperty("单据日期")
        @JSONField(format = "yyyy年MM月dd日")
        private Date billDate;

        @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易")
        private String formCommerce;

        @ApiModelProperty("数/重量")
        private String productNumStr;

        @ApiModelProperty("包装情况")
        private String packageType;

        @ApiModelProperty("原产地")
        private String originPlace;

    }
}
