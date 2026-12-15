package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.vo.req.attendance.HrAttShiftPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftReferenceGroupRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 行政考勤班次 Mapper。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Mapper
public interface HrAttShiftMapper extends BaseMapper<HrAttShift> {

    /**
     * 分页查询班次列表。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    @DataScope(tableAlias = "s", tableColumn = "create_by")
    Page<HrAttShiftPageRespVo> selectShiftPage(Page<HrAttShiftPageRespVo> page,
                                               @Param("reqVo") HrAttShiftPageReqVo reqVo);

    /**
     * 按组织+名称统计，用于名称唯一性校验。
     *
     * @param orgId     组织ID
     * @param shiftName 班次名称
     * @param excludeId 排除的主键ID（修改时使用，可为null）
     * @return 命中数量
     */
    int countByName(@Param("orgId") Long orgId,
                    @Param("shiftName") String shiftName,
                    @Param("excludeId") Long excludeId);

    /**
     * 批量查询当前及未来有效配置引用班次的去重考勤组名单，用于预检、删除阻断及修改传播。
     *
     * @param orgId 组织ID
     * @param shiftIds 非空稳定班次主档ID集合
     * @param businessDate 当前业务日期
     * @return 按组ID排序的去重引用组名单
     */
    List<HrAttShiftReferenceGroupRespVo> listGroupReferences(@Param("orgId") Long orgId,
                                                             @Param("shiftIds") List<Long> shiftIds,
                                                             @Param("businessDate") LocalDate businessDate);

    /**
     * 按稳定班次ID读取最新内容投影。
     *
     * @param id 稳定班次ID
     * @return 主档及最新版本，不存在时为空
     */
    HrAttShift selectLatest(@Param("id") Long id);

    /**
     * 批量读取管理侧最新班次。
     *
     * @param ids 稳定班次ID集合
     * @return 最新内容投影
     */
    List<HrAttShift> selectLatestByIds(@Param("ids") List<Long> ids);

    /**
     * 按不可变版本读取运行内容，保留已删除主档的历史版本。
     *
     * @param orgId 可信组织ID
     * @param ids   班次版本ID
     * @return 明确版本的内容投影
     */
    List<HrAttShift> selectByVersionIds(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);
}
