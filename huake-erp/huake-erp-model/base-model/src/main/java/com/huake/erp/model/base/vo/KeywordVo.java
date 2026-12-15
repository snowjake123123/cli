package com.huake.erp.model.base.vo;

import cn.hutool.core.text.CharSequenceUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * @author xiaokang
 * @since 2023-02-02
 */
@Setter
@Getter
@ToString(callSuper = true)
@NoArgsConstructor
public class KeywordVo extends PermissionParamVo {

    @Serial
    private static final long serialVersionUID = 7890199010775571866L;

    @ApiModelProperty("当前登录用户组织id")
    private Long orgId;

    /**
     * 搜索关键字
     */
    @ApiModelProperty("搜索关键字")
    private String keyword;

    @ApiModelProperty("漏斗关键字搜索")
    private String funnelKeyword;

    @ApiModelProperty("漏斗字段排序")
    private List<String> funnelSorts;

    /**
     * 应用关键字
     */
    @ApiModelProperty("app端搜索关键字")
    private String appKeyword;


    public String getKeyword() {
        return CharSequenceUtil.trim(keyword);
    }
}

