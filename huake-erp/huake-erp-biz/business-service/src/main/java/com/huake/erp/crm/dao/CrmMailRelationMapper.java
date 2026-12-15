package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmMailRelation;
import com.huake.erp.crm.vo.req.CrmMailPageReqVo;
import com.huake.erp.crm.vo.resp.CrmMailPageRespVo;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.req.SysContactEmailVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件与客户关系Mapper
 *
 * @author lwk
 * @date 2025/08/07
 */
@Mapper
public interface CrmMailRelationMapper extends BaseMapper<CrmMailRelation> {
    @InterceptorIgnore(tenantLine = "true")
    int batchSaveCrmMailRelation(@Param("crmMailRelations") List<CrmMailRelation> crmMailRelations,
                                 @Param("tableName") String tableName);

    void deleteCrmMailRelation(@Param("customerId") Long customerId, @Param("mailAddressList") List<String> mailAddressList);

    /**
     * 分页查询历史邮件
     *
     * @param page  分页数据
     * @param reqVo 查询条件
     * @return 客户跟进记录
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<CrmMailPageRespVo> historyMailPage(@Param("page") Page<CrmMailPageRespVo> page,
                                            @Param("record") CrmMailPageReqVo reqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmMailRelation> getListByCustomerIds(@Param("customerIds") List<Long> customerIds,
                                               @Param("orgId") Long orgId,
                                               @Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    void deleteByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 查询客户已存在的「邮件id|收件邮箱」组合
     *
     * <p>同一封邮件发给客户的多个联系邮箱会产生多条记录（customerId、mailId 相同，mail 不同），
     * 属于业务上的正常数据，因此幂等键必须带上 mail。</p>
     *
     * @param customerId 客户id
     * @param orgId      组织id
     * @param tenantId   租户id
     * @return 已关联的「邮件id|收件邮箱」组合集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<String> selectExistMailKeysByCustomerId(@Param("customerId") Long customerId,
                                                 @Param("orgId") Long orgId,
                                                 @Param("tenantId") Long tenantId);

    /**
     * 根据邮件ID删除
     *
     * @param mailIds 邮件ID集合
     */
    void deleteByMailIds(@Param("mailIds") List<Long> mailIds);


    /**
     * 根据条件查询联系人信息
     *
     * @param sysContactEmailVo 查询条件
     * @return 联系人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysContact> getContactByEmails(SysContactEmailVo sysContactEmailVo);
}
