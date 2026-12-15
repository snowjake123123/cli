package com.huake.erp.business.entity.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * 校验同一产品实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-11
 */
@Getter
@Setter
@ApiModel("校验同一产品实体类")
public class VerifySameProduct implements Serializable {

    @Serial
    private static final long serialVersionUID = -1224192926618846167L;

    @ApiModelProperty(value = "产品中文名称")
    private final String pdCnName;

    @ApiModelProperty(value = "产品中文规格")
    private final String specsCnName;

    @ApiModelProperty(value = "产品中文型号")
    private final String pdCnModel;

    public VerifySameProduct(String pdCnName, String specsCnName, String pdCnModel) {
        this.pdCnName = pdCnName == null ? "" : pdCnName;
        this.specsCnName = specsCnName == null ? "" : specsCnName;
        this.pdCnModel = pdCnModel == null ? "" : pdCnModel;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof VerifySameProduct that)) {
            return false;
        }
        return Objects.equals(pdCnName, that.pdCnName) &&
                Objects.equals(specsCnName, that.specsCnName) &&
                Objects.equals(pdCnModel, that.pdCnModel);
    }

    @Override
    public int hashCode() {
        return Objects.hash(pdCnName, specsCnName, pdCnModel);
    }
}
