package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * 用于分组的键类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-12
 */
@Getter
@Setter
@ApiModel("用于分组的键类")
public class UserDeptKey implements Serializable {

    @Serial
    private static final long serialVersionUID = -7759715274040207802L;

    private final Long userId;
    private final Long deptId;
    private final Integer type;

    public UserDeptKey(Long userId, Long deptId, Integer type) {
        this.userId = userId;
        this.deptId = deptId;
        this.type = type;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof UserDeptKey that)) {
            return false;
        }
        return Objects.equals(userId, that.userId) && Objects.equals(deptId, that.deptId) && Objects.equals(type, that.type);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, deptId,  type);
    }

    @Override
    public String toString() {
        return "UserDeptKey{" +
                "userId=" + userId +
                ", deptId=" + deptId +
                ", type=" + type +
                '}';
    }

}
