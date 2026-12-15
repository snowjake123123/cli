package com.huake.erp.product.vo.resp;

import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;

/**
 * 产品附件信息
 *
 * @author xiaokang
 * @since 2024-09-13
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "产品附件信息")
public class PdBizFileResp extends BizFileResp {

    @Serial
    private static final long serialVersionUID = 6192874103821476664L;

    @ApiModelProperty(value = "产品编码|产品sku编码")
    private String objCode;

}
