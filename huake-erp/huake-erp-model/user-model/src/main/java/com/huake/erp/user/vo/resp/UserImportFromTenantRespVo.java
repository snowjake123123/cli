package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 从租户导入用户-导入结果响应
 *
 * @author kimi
 * @since 2024-10-24
 */
@Getter
@Setter
@ToString
@ApiModel(value = "UserImportFromTenantRespVo", description = "从租户导入用户-导入结果响应")
public class UserImportFromTenantRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -488890519263246517L;

    @ApiModelProperty("成功导入数量")
    private Integer successCount = 0;

    @ApiModelProperty("失败列表")
    private List<UserImportFailVo> failList = new ArrayList<>();

    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    @ApiModel(value = "UserImportFailVo", description = "导入失败记录")
    public static class UserImportFailVo implements Serializable {

        @Serial
        private static final long serialVersionUID = -488890519263246518L;

        @ApiModelProperty("用户ID")
        private Long userId;

        @ApiModelProperty("姓名")
        private String realName;

        @ApiModelProperty("失败原因")
        private String reason;

        public UserImportFailVo(Long userId, String realName, String reason) {
            this.userId = userId;
            this.realName = realName;
            this.reason = reason;
        }
    }
}
