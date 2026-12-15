package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 报关单证新增入参对象
 *
 * @author jiangzc
 * @since 2025-07-25
 */

@Getter
@Setter
@ToString
@ApiModel("根据产品获得单证要素")
public class WmsDeclarationDocumentPdSettingQueryVo implements Serializable {


    @ApiModelProperty
    private List<PdInfo> pdInfos;

    @Getter
    @Setter
    public static class PdInfo {
        @ApiModelProperty("源单类型")
        private Long pdId;

        @ApiModelProperty("源单Id")
        private String pdName;
    }
}
