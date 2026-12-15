package com.huake.erp.wms.vo.resp.declaration;

import com.alibaba.fastjson2.annotation.JSONField;
import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-03-19
 */

@Getter
@Setter
public class WmsDeclarationElementsPrintResp extends PrintModel {

    @Serial
    private static final long serialVersionUID = 3320510319538657472L;

    @JSONField(format = "yyyy-MM-dd")
    private Date billDate;

    private List<ProductDescription> pdDescriptions;

    @Getter
    @Setter
    public static class ProductDescription {
        @ApiModelProperty("申报要素设置信息")
        private String settingInfos;
    }


}
