package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.report.CoWrOperationLog;
import com.huake.erp.co.vo.req.report.CoWrLogPageReqVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrLogPageRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 工作报告中心-操作日志 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrOperationLogMapper extends BaseMapper<CoWrOperationLog> {

    /**
     * 操作日志分页查询（数据权限锚定操作人）
     *
     * @param page  分页参数
     * @param reqVo 查询参数
     * @return 操作日志分页结果
     */
    @DataScope(tableAlias = "l", tableColumn = "operator_id")
    Page<CoWrLogPageRespVo> page(Page<CoWrLogPageRespVo> page, @Param("reqVo") CoWrLogPageReqVo reqVo);

    /**
     * 操作日志动态漏斗查询（数据权限锚定操作人）
     *
     * @param page  分页参数
     * @param reqVo 查询参数（funnelFieldType 指定漏斗字段）
     * @return 漏斗选项分页结果
     */
    @DataScope(tableAlias = "l", tableColumn = "operator_id")
    Page<CoWrFunnelItemVo> funnel(Page<CoWrFunnelItemVo> page, @Param("reqVo") CoWrLogPageReqVo reqVo);
}
