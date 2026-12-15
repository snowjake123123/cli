package com.huake.erp.model.system.entity;

  import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.enums.PcsBillOperationScenarioEnum;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.util.StringUtils;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 系统单据表配置(SysRuleBill)表实体类
 *
 * @author wangkai
 * @since 2023-03-15
 */

@Setter
@Getter
@ToString
@TableName(value = "sys_rule_bill")
@ApiModel(value = "SysRuleBill", description = "系统单据表 实体类")
public class SysRuleBill implements Serializable {
    @Serial
    private static final long serialVersionUID = -88550322821661524L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "单据ID")
    private Long id;

    @ApiModelProperty(value = "单据代码", required = true)
    @NotBlank(message = "{NotBlank.SysRuleBill.billCode}")
    private String billCode;

    @ApiModelProperty(value = "单据名称", required = true)
    @NotBlank(message = "{NotBlank.SysRuleBill.billName}")
    private String billName;

    @ApiModelProperty(value = "系统单据操作场景 默认为提交场景")
    private String billOperationScene = PcsBillOperationScenarioEnum.SUBMIT.getCode() + "";

    @ApiModelProperty(value = "模块ID", required = true)
    @NotNull(message = "{NotNull.SysRuleBill.moduleId}")
    private Long moduleId;

    @ApiModelProperty(value = "菜单ID", required = true)
    private Long menuId;

    @ApiModelProperty(value = "可否配置流程 true-是 false-否", required = true)
    private Boolean isApproveEnable;

    @ApiModelProperty(value = "可否配置编码规则 true-是 false-否", required = true)
    private Boolean isCodeRuleEnable;

    @ApiModelProperty(value = "可否配置打印模板 true-是 false-否", required = true)
    private Boolean isPrintEnable;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "账号Id")
    private Long createBy;

    @ApiModelProperty(value = "账号名称")
    private String createName;

    @ApiModelProperty(value = "模块名称")
    @TableField(exist = false)
    private String moduleName;

    @ApiModelProperty(value = "菜单名称")
    @TableField(exist = false)
    private String menuName;

    @ApiModelProperty(value = "系统单据操作场景列表")
    @TableField(exist = false)
    private List<DownListVo> billOperationSceneList = new ArrayList<>();

    // ====================== 核心：自动解析逗号分隔场景 ======================
    public List<DownListVo> getBillOperationSceneList() {
        // 如果已经有值，直接返回
        if (billOperationSceneList != null && !billOperationSceneList.isEmpty()) {
            return billOperationSceneList;
        }

        // 空值判断
        if (CharSequenceUtil.isBlank(billOperationScene)) {
            return new ArrayList<>();
        }

        // 按逗号分割 → 转成 DownListVo
        List<DownListVo> list = Arrays.stream(billOperationScene.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(code -> {
                    DownListVo vo = new DownListVo();
                    vo.setId(Long.parseLong(code));          // ID = 枚举code
                    vo.setValue(getSceneNameByCode(code)); // Value = 枚举名称
                    return vo;
                })
                .collect(Collectors.toList());
        this.billOperationSceneList = list;
        return list;
    }

    /**
     * 根据code获取场景名称（从你的枚举里拿）
     */
    private String getSceneNameByCode(String code) {
        try {
            return PcsBillOperationScenarioEnum.getByCode(Integer.parseInt(code)).getDesc();
        } catch (Exception e) {
            return "未知场景";
        }
    }
    // ======================================================================
}
