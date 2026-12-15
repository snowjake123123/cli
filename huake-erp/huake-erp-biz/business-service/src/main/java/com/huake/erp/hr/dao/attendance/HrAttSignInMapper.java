package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttSignIn;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInScopeReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInPageRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行政考勤工作签到记录 Mapper。
 *
 * <p>权限准备入口按user_id解析一次DataScope，列表、漏斗与详情统一消费该范围；onlySelf限定本人。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Mapper
public interface HrAttSignInMapper extends BaseMapper<HrAttSignIn> {

    /**
     * 按服务端用户数据权限分页查询签到记录。
     *
     * @param page  分页对象
     * @param reqVo 查询条件（继承 PageVO，自带 keyword/sorts；含 startDate/endDate/statuses/objectTypes/scope/currentUserId）
     * @return 列表分页结果
     */
    Page<HrAttSignInPageRespVo> selectSignInPage(Page<HrAttSignInPageRespVo> page,
                                                 @Param("reqVo") HrAttSignInPageReqVo reqVo);

    /**
     * 动态漏斗-签到用户：按 page_base_where 过滤后返回去重的 user_id + user_name。
     *
     * @param page  分页对象
     * @param reqVo 查询条件（含 funnelKeyword/funnelSorts）
     * @return 去重用户分页（id=user_id, value=user_name）
     */
    Page<DownListVo> funnelSignInUser(Page<DownListVo> page,
                                      @Param("reqVo") HrAttSignInPageReqVo reqVo);

    /**
     * 判断当前组织的授权用户范围是否包含本人以外的真实账号，与签到事实数量无关。
     * 权限准备入口调用此方法，由DataScope同时填充后续查询共用的权限SQL，不在取数时重复解析。
     */
    @DataScope(tableAlias = "r", tableColumn = "user_id")
    boolean hasVisibleTeam(@Param("reqVo") HrAttSignInScopeReqVo reqVo);

    /**
     * 详情按与列表相同的组织和人员权限重新校验。
     */
    boolean canView(@Param("id") Long id, @Param("reqVo") HrAttSignInScopeReqVo reqVo);
}
