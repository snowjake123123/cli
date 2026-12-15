package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.vo.req.BpPartnerPageReqVo;
import com.huake.erp.bp.vo.resp.BpJointNameExtRespVo;
import com.huake.erp.bp.vo.resp.BpPartnerPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-02-28
 */
@Mapper
public interface BpCommonMapper {

    /**
     * 获取未拼接的分类名称和分管人名称
     *
     * @param ids 档案id集合
     * @return 信息
     */
    List<BpJointNameExtRespVo> getCategoryNameAndChargeUserNameByArchivesIds(@Param("ids") List<Long> ids);

    /**
     * 分页查询业务伙伴（UNION ALL 供货商、承运商、服务商）
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 业务伙伴分页数据
     */
    Page<BpPartnerPageVo> findPartnerPage(@Param("page") Page<BpPartnerPageVo> page,
                                          @Param("reqVo") BpPartnerPageReqVo reqVo);

}
