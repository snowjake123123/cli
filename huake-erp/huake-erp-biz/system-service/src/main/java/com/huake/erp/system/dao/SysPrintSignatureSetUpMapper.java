package com.huake.erp.system.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysPrintSignatureSetUp;
import com.huake.erp.model.system.vo.resp.SysPrintSignatureSetUpRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 审核签名表 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Mapper
public interface SysPrintSignatureSetUpMapper extends JhBaseMapper<SysPrintSignatureSetUp> {

    /**
     * 根据单据ID查询审核签名
     *
     * @param billId 单据id
     * @param userId 用户id
     * @param orgId  组织id
     * @return 审核签名
     */
    List<SysPrintSignatureSetUpRespVo> getByPrintSignatureSetUp(@Param("billId") Long billId,
                                                                @Param("userId") Long userId,
                                                                @Param("orgId") Long orgId);


    /**
     * 查询单据设置的审核签名人员
     *
     * @param billId 单据类型ID
     * @param orgId  组织ID
     * @return #{@link SysPrintSignatureSetUp}
     */
    List<SysPrintSignatureSetUp> getPrintSignature(@Param("billId") Long billId, @Param("orgId") Long orgId);
}
