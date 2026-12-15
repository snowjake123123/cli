package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bp.entity.BpChargeUser;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-29
 */
@Mapper
public interface BpChargeUserMapper extends BaseMapper<BpChargeUser> {

    /**
     * 批量插入分管人供货商关联信息
     *
     * @param chargeUserList 分管人ids
     * @return 插入条数
     */
    int insertBatch(@Param("chargeUserList") List<BpChargeUser> chargeUserList);

    /**
     * 批量删除供货商分管人关联信息
     *
     * @param value 关联类型
     * @param ids   供货商id
     * @return 删除条数
     */
    int removeBatchIds(@Param("value") Integer value, @Param("ids") List<Long> ids);

    /**
     * 根据ojbId查询相关分管人信息
     *
     * @param id      供货商/承运商/服务商 id
     * @param objType 业务伙伴类型
     * @return 分管人信息
     */
    List<BpChargeUserRespVo> findByObjId(@Param("id") Long id, @Param("objType") Integer objType);

    /**
     * 获取分管人信息集合
     *
     * @param id      关联id
     * @param objType 关联类型
     * @param orgId   组织id
     * @return 分管人信息集合
     */
    List<BpChargeUserRespVo> getChargeUserList(@Param("id") Long id, @Param("objType") Integer objType,
                                               @Param("orgId") Long orgId);

    /**
     * 获取分管人userId集合
     *
     * @param objId   关联id
     * @param objType 关联类型
     * @param orgId   组织id
     * @return 分管人信息集合
     */
    List<Long> getBpChargeUserId(@Param("objId") Long objId, @Param("objType") Integer objType, @Param("orgId") Long orgId);

    /**
     * 根据userId获取关联的档案信息
     *
     * @param chargeUserId userId
     * @return 档案信息
     */
    List<MailArchiveInfo> getBpArchiveByUserId(@Param("chargeUserId") Long chargeUserId, @Param("orgId") Long orgId);

}
