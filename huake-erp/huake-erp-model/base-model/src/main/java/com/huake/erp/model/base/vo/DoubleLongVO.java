package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-20
 */
@Getter
@Setter
@ToString
@ApiModel("DoubleLongVO")
public class DoubleLongVO implements Serializable {
    @Serial
    private static final long serialVersionUID = -7688967170965976299L;

    @ApiModelProperty("第一个id，通常为主单ID")
    private Long firstId;

    @ApiModelProperty("第二个id，通常为关联订单ID")
    private Long secondId;

    public DoubleLongVO() {
    }

    public DoubleLongVO(Long firstId, Long secondId) {
        this.firstId = firstId == null ? 0L : firstId;
        this.secondId = secondId == null ? 0L : secondId;
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DoubleLongVO that)) {
            return false;
        }
        return Objects.equals(firstId, that.firstId) &&
                Objects.equals(secondId, that.secondId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(firstId, secondId);
    }

}
