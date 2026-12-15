package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.hr.entity.PerfIndicatorBaseInfo;
import com.huake.erp.hr.vo.req.PerfIndicatorBaseInfoPageReqVo;
import com.huake.erp.hr.vo.resp.PerfIndicatorBaseInfoPageRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 绩效指标基本信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Mapper
public interface PerfIndicatorBaseInfoMapper extends JhBaseMapper<PerfIndicatorBaseInfo> {

    /**
     * 绩效指标-分页查询
     *
     * @param page  分页对象
     * @param reqVo 请求参数
     * @return 分页结果
     */
    @AccessControl(post = true, dept = true)
    Page<PerfIndicatorBaseInfoPageRespVo> page(@Param("page") Page<PerfIndicatorBaseInfoPageRespVo> page,
                                               @Param("reqVo") PerfIndicatorBaseInfoPageReqVo reqVo);

    /**
     * 绩效指标-查询是否有全景权限
     *
     * @param permissionVo 权限参数
     * @return 是否有全景权限
     */
    @AccessControl(post = true, dept = true)
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
