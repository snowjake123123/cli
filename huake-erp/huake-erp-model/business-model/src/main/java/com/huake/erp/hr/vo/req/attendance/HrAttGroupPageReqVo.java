package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 考勤组分页查询请求。
 *
 * <p>模糊搜索复用 {@link PageVO#getKeyword()}；
 * orgId 由 KeywordVo 携带，Service 补齐。</p>
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组分页查询请求")
public class HrAttGroupPageReqVo extends PageVO {

    // ---------- 漏斗多选过滤（漏斗之间互不影响，漏斗查询只使用 page_base_where） ----------

    @ApiModelProperty("漏斗-负责人用户ID多选")
    private List<Long> leaderUserIds;

    @ApiModelProperty("漏斗-考勤类型多选：1固定班制 2排班制 3自由班制")
    private List<Integer> attTypes;

    @ApiModelProperty("漏斗-考勤方式多选：0未配置 1地点 2Wi-Fi 3地点+Wi-Fi")
    private List<Integer> punchModes;
}
